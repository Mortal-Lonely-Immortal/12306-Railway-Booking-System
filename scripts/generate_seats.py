#!/usr/bin/env python3
"""
Generate seat data for ALL trains using the real TrainTypeSeatConstant layout.

Usage:
  python generate_seats.py                          # today + 2 days (default)
  python generate_seats.py 2026-06-24               # single date
  python generate_seats.py 2026-06-24 2026-06-30    # date range
  python generate_seats.py 2026-06-24 2026-06-30 --cars 8  # limit carriages

Seat layout mirrors TrainTypeSeatConstant.java:
  CRH2: 16 carriages, ~1220 seat positions (动车)
  CRH5: 16 carriages, ~1244 seat positions (all other types)

Sharding: DB = train_number_id % 5 (0→5), Table = train_number_id % 10 (0→10)
"""

import sys
import os
import time
import datetime
import threading
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor, as_completed

import pymysql

# ============================================================
# Config
# ============================================================

MYSQL_HOST = "127.0.0.1"
MYSQL_USER = os.environ.get("MYSQL_USER", "root")
MYSQL_PASSWORD = os.environ.get("MYSQL_PASSWORD", "123456")
TEST1_DB = "test1"

DB_SEAT = {1: "db_seat_1", 2: "db_seat_2", 3: "db_seat_3", 4: "db_seat_4", 5: "db_seat_5"}

BATCH_SIZE = 2000
MAX_WORKERS = 5  # one per shard DB
DEFAULT_CAR_LIMIT = None  # None = all carriages; set to 5 for fewer seats

# ============================================================
# Seat layout (mirrors TrainTypeSeatConstant)
# ============================================================

# CRH2 carriage row counts (index 0 is padding)
CRH2_ROWS = [0, 11, 20, 17, 20, 11, 20, 13, 13, 11, 20, 17, 20, 11, 20, 13, 13]

# CRH2 special seat counts per (carriage, row): default 5
_CRH2_SPECIAL = {}
for r in range(1, 13):
    _CRH2_SPECIAL[(7, r)] = 4
    _CRH2_SPECIAL[(15, r)] = 4
_CRH2_SPECIAL[(7, 13)] = 3
_CRH2_SPECIAL[(8, 1)] = 4
_CRH2_SPECIAL[(16, 1)] = 4

# CRH5 carriage row counts
CRH5_ROWS = [0, 15, 19, 19, 19, 19, 9, 16, 15, 15, 19, 19, 19, 19, 9, 16, 15]

_CRH5_SPECIAL = {}
for r in range(1, 16):
    _CRH5_SPECIAL[(8, r)] = 4
    _CRH5_SPECIAL[(16, r)] = 4
_CRH5_SPECIAL[(1, 1)] = 4
_CRH5_SPECIAL[(2, 1)] = 3
_CRH5_SPECIAL[(3, 1)] = 3
_CRH5_SPECIAL[(4, 1)] = 3
_CRH5_SPECIAL[(5, 1)] = 3
_CRH5_SPECIAL[(6, 1)] = 3
_CRH5_SPECIAL[(6, 9)] = 4
_CRH5_SPECIAL[(7, 1)] = 3
_CRH5_SPECIAL[(7, 16)] = 1
_CRH5_SPECIAL[(9, 1)] = 4
_CRH5_SPECIAL[(10, 1)] = 3
_CRH5_SPECIAL[(11, 1)] = 3
_CRH5_SPECIAL[(12, 1)] = 3
_CRH5_SPECIAL[(13, 1)] = 3
_CRH5_SPECIAL[(14, 1)] = 3
_CRH5_SPECIAL[(14, 9)] = 4
_CRH5_SPECIAL[(15, 1)] = 3
_CRH5_SPECIAL[(15, 16)] = 1


def get_carriage_rows(train_type):
    """Return carriage row counts list for the given train type."""
    if train_type == "动车":
        return CRH2_ROWS
    else:
        return CRH5_ROWS


def get_special(train_type):
    if train_type == "动车":
        return _CRH2_SPECIAL
    else:
        return _CRH5_SPECIAL


def get_seat_level(train_type, carriage):
    """Seat level: 0=TOP, 1=GRADE_1, 2=GRADE_2."""
    if train_type == "动车":
        if carriage == 1:
            return 0
        if carriage == 2:
            return 1
        return 2
    else:
        # CRH5: last carriage = TOP, second-last = GRADE_1
        total_cars = len(CRH5_ROWS) - 1  # 16
        if carriage == total_cars:
            return 0
        if carriage == total_cars - 1:
            return 1
        return 2


def generate_seat_positions(train_type, car_limit=None):
    """Generate (carriage, row, seat, seat_level) tuples.

    Args:
        train_type: "动车" or other
        car_limit: if set, only generate for carriages 1..car_limit
    """
    carriage_rows = get_carriage_rows(train_type)
    special = get_special(train_type)
    max_car = len(carriage_rows) - 1
    if car_limit:
        max_car = min(car_limit, max_car)

    positions = []
    for carriage in range(1, max_car + 1):
        order = 0
        seat_level = get_seat_level(train_type, carriage)
        for row in range(1, carriage_rows[carriage] + 1):
            count = special.get((carriage, row), 5)
            for seat in range(order + 1, order + count + 1):
                positions.append((carriage, row, seat, seat_level))
            order += count
    return positions


# ============================================================
# Sharding helpers
# ============================================================

def db_shard(train_number_id):
    r = train_number_id % 5
    return 5 if r == 0 else r


def table_shard(train_number_id):
    r = train_number_id % 10
    return 10 if r == 0 else r


def table_name(train_number_id):
    return f"train_seat_{table_shard(train_number_id)}"


# ============================================================
# Money helper (mirrors Java splitSeatMoney)
# ============================================================

def split_money(money_str):
    """Split money string into {seat_level: price}. Default 100 if empty."""
    if not money_str:
        return {0: 100, 1: 100, 2: 100}
    parts = money_str.split("/")
    result = {}
    for i, p in enumerate(parts):
        try:
            result[i] = int(float(p))
        except ValueError:
            result[i] = 100
    for level in range(3):
        if level not in result:
            result[level] = 100
    return result


# ============================================================
# Data loading
# ============================================================

def load_data():
    """Load all trains and details."""
    conn = pymysql.connect(host=MYSQL_HOST, user=MYSQL_USER,
                           password=MYSQL_PASSWORD, database=TEST1_DB,
                           charset="utf8mb4")
    try:
        with conn.cursor() as cur:
            cur.execute("SELECT id, name, train_type FROM train_number ORDER BY id")
            trains = {}
            for row in cur.fetchall():
                trains[row[0]] = {"name": row[1], "train_type": row[2]}

            cur.execute(
                "SELECT train_number_id, from_station_id, to_station_id, "
                "relative_minute, wait_minute, money, station_index "
                "FROM train_number_detail ORDER BY train_number_id, station_index"
            )
            details = defaultdict(list)
            for row in cur.fetchall():
                details[row[0]].append({
                    "from_station_id": row[1],
                    "to_station_id": row[2],
                    "relative_minute": row[3],
                    "wait_minute": row[4],
                    "money": row[5],
                    "station_index": row[6],
                })
        return trains, details
    finally:
        conn.close()


# ============================================================
# Seat generation
# ============================================================

def generate_for_train(train_id, train_info, detail_list, dates, car_limit):
    """Generate all seat rows for one train for all specified dates.

    Returns (db_num, table, rows_list) where rows_list is flat list of tuples.
    """
    train_type = train_info["train_type"]
    positions = generate_seat_positions(train_type, car_limit)

    db_num = db_shard(train_id)
    tbl = table_name(train_id)

    rows = []

    for d in dates:
        ticket = d.strftime("%Y%m%d")
        base_dt = datetime.datetime.combine(d, datetime.time(8, 0))

        accumulated_minute = 0
        for detail in detail_list:
            from_dt = base_dt + datetime.timedelta(minutes=accumulated_minute)
            to_dt = base_dt + datetime.timedelta(minutes=detail["relative_minute"])

            money_map = split_money(detail["money"])

            for carriage, row, seat, seat_level in positions:
                money = money_map.get(seat_level, 100)
                show = f"{carriage}车{row}排{seat}座"
                rows.append((
                    ticket,
                    0,  # user_id
                    0,  # traveller_id
                    train_id,
                    carriage,
                    row,
                    seat,
                    seat_level,
                    from_dt.strftime("%Y-%m-%d %H:%M:%S"),
                    to_dt.strftime("%Y-%m-%d %H:%M:%S"),
                    money,
                    show,
                    1,  # status = available
                    detail["from_station_id"],
                    detail["to_station_id"],
                ))

            accumulated_minute += detail["relative_minute"] + detail["wait_minute"]

    return db_num, tbl, rows


# ============================================================
# DB insert worker (one per shard DB)
# ============================================================

def insert_worker(db_num, tasks, total_trains, car_limit, dates):
    """Generate and insert seats for all trains assigned to this DB shard."""
    db_name = DB_SEAT[db_num]
    conn = pymysql.connect(host=MYSQL_HOST, user=MYSQL_USER,
                           password=MYSQL_PASSWORD, database=db_name,
                           charset="utf8mb4", autocommit=False)
    try:
        with conn.cursor() as cur:
            db_rows = 0
            for i, (train_id, train_info, detail_list) in enumerate(tasks):
                t0 = time.time()
                _, tbl, rows = generate_for_train(train_id, train_info, detail_list, dates, car_limit)

                # Batch insert
                for start in range(0, len(rows), BATCH_SIZE):
                    batch = rows[start:start + BATCH_SIZE]
                    placeholders = ", ".join(
                        ["(%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)"] * len(batch))
                    sql = (
                        f"INSERT INTO {tbl} "
                        "(ticket, user_id, traveller_id, train_number_id, carriage_number, "
                        "`row_number`, seat_number, seat_level, train_start, train_end, "
                        "money, show_number, status, from_station_id, to_station_id) VALUES "
                    ) + placeholders
                    flat = [val for row in batch for val in row]
                    cur.execute(sql, flat)
                    conn.commit()

                db_rows += len(rows)
                elapsed = time.time() - t0
                if (i + 1) % 50 == 0 or i == 0:
                    print(f"  [DB{db_num}] {i+1}/{len(tasks)} trains, "
                          f"last: {len(rows)} seats in {elapsed:.1f}s, "
                          f"total: {db_rows:,} rows", flush=True)

            print(f"  [DB{db_num}] DONE: {len(tasks)} trains, {db_rows:,} rows total", flush=True)
            return db_rows
    finally:
        conn.close()


# ============================================================
# Main
# ============================================================

def parse_args():
    args = [a for a in sys.argv[1:] if not a.startswith("--cars")]
    car_limit = DEFAULT_CAR_LIMIT

    for i, a in enumerate(sys.argv[1:]):
        if a == "--cars" and i + 1 < len(sys.argv) - 1:
            car_limit = int(sys.argv[i + 2])
            break

    if len(args) == 0:
        today = datetime.date.today()
        dates = [today + datetime.timedelta(days=i) for i in range(3)]
    elif len(args) == 1:
        dates = [datetime.date.fromisoformat(args[0])]
    elif len(args) >= 2:
        start = datetime.date.fromisoformat(args[0])
        end = datetime.date.fromisoformat(args[1])
        dates = [start + datetime.timedelta(days=i) for i in range((end - start).days + 1)]

    return dates, car_limit


def main():
    dates, car_limit = parse_args()

    print(f"Generating seats for {len(dates)} day(s): "
          f"{dates[0].strftime('%Y-%m-%d')} to {dates[-1].strftime('%Y-%m-%d')}")
    print(f"Carriage limit: {car_limit or 'ALL'}")
    print(f"Batch size: {BATCH_SIZE}, Workers: {MAX_WORKERS}")

    print("\nLoading train data from MySQL...")
    trains, details = load_data()
    print(f"Loaded {len(trains)} trains, {sum(len(v) for v in details.values()):,} detail segments")

    # Filter to trains with details
    active = {tid: info for tid, info in trains.items() if tid in details and details[tid]}
    print(f"Active trains (with details): {len(active):,}")

    # Count positions
    sample_crh2 = len(generate_seat_positions("动车", car_limit))
    sample_crh5 = len(generate_seat_positions("高速", car_limit))
    print(f"Seat positions per segment: CRH2={sample_crh2}, CRH5={sample_crh5}")

    # Group by DB shard
    db_tasks = defaultdict(list)
    for tid, info in active.items():
        db_tasks[db_shard(tid)].append((tid, info, details[tid]))

    # Estimate total rows
    total_estimate = 0
    for db_num, tasks in db_tasks.items():
        for tid, info, detail_list in tasks:
            n_segments = len(detail_list)
            positions = sample_crh2 if info["train_type"] == "动车" else sample_crh5
            total_estimate += n_segments * positions * len(dates)

    print(f"\nEstimated total rows: {total_estimate:,}")
    print("\nPer-DB distribution:")
    for db_num in sorted(db_tasks.keys()):
        print(f"  DB{db_num} ({DB_SEAT[db_num]}): {len(db_tasks[db_num]):,} trains")

    # Confirm
    resp = input(f"\nProceed? (y/n): ").strip().lower()
    if resp != "y":
        print("Aborted.")
        return

    start_time = time.time()
    print("\nGenerating and inserting...")

    total_rows = 0
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as executor:
        futures = {}
        for db_num, tasks in db_tasks.items():
            f = executor.submit(insert_worker, db_num, tasks, len(active), car_limit, dates)
            futures[f] = db_num

        for f in as_completed(futures):
            db_num = futures[f]
            try:
                rows = f.result()
                total_rows += rows
            except Exception as e:
                print(f"[DB{db_num}] FAILED: {e}", flush=True)
                import traceback
                traceback.print_exc()

    elapsed = time.time() - start_time
    print(f"\n{'='*60}")
    print(f"COMPLETE: {total_rows:,} rows in {elapsed:.1f}s "
          f"({total_rows/elapsed:,.0f} rows/sec)")
    print(f"{'='*60}")


if __name__ == "__main__":
    main()
