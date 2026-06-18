#!/usr/bin/env python3
"""
Generate seat data for specific trains and dates.

Usage:
  python generate_seats_v2.py 2026-06-18 1155 328   # Generate for 三亚→东方 on June 18
  python generate_seats_v2.py 2026-06-18              # Generate for all trains on June 18
  python generate_seats_v2.py 2026-06-12 2026-06-18  # Generate for date range

For each train covering the from→to station pair:
  - Read train_number_detail to get route and station pairs
  - Get carriage count from train_number.seat_num
  - Generate seats with proper sharding (db_seat_N.train_seat_M)
  - Insert into MySQL

Seat layout (per carriage): 5 rows × 5 seats (A=1,B=2,C=3,D=4,F=5)
Seat levels: carriage 1=business(3), carriage 2=first(2), carriage 3+=second(1)
Money = base fare × seat level multiplier
"""

import pymysql
import sys
import os
from datetime import datetime, timedelta
from collections import defaultdict

MYSQL = {"host": "127.0.0.1", "user": os.environ.get("MYSQL_USER", "root"), "password": os.environ.get("MYSQL_PASSWORD", ""), "charset": "utf8mb4"}
SEAT_LEVEL_MULT = {1: 1.0, 2: 1.5, 3: 2.5}  # second class, first class, business class

ROWS_PER_CAR = 5    # 5 rows per carriage
SEATS_PER_ROW = 5   # 5 seats per row
SEAT_LETTERS = {1: 'A', 2: 'B', 3: 'C', 4: 'D', 5: 'F'}


def db_index(train_number_id):
    r = train_number_id % 5
    return r if r != 0 else 5


def table_index(train_number_id):
    r = train_number_id % 10
    return r if r != 0 else 10


def get_db_table(train_number_id):
    return f"db_seat_{db_index(train_number_id)}", f"train_seat_{table_index(train_number_id)}"


def parse_args():
    """Parse command line args: python script.py DATE [from_station_id to_station_id]"""
    if len(sys.argv) < 2:
        print("Usage: python generate_seats_v2.py DATE [from_station_id to_station_id]")
        print("  DATE: '2026-06-18' or '2026-06-12 2026-06-18' for range")
        sys.exit(1)

    dates = []
    if len(sys.argv) >= 3 and sys.argv[2].isdigit():
        # Single date: python script.py 2026-06-18 1155 328
        dates = [sys.argv[1]]
        from_sid = int(sys.argv[2]) if len(sys.argv) > 2 else None
        to_sid = int(sys.argv[3]) if len(sys.argv) > 3 else None
    elif len(sys.argv) >= 3:
        # Date range: python script.py 2026-06-12 2026-06-18
        start = datetime.strptime(sys.argv[1], "%Y-%m-%d")
        end = datetime.strptime(sys.argv[2], "%Y-%m-%d")
        dates = [(start + timedelta(days=i)).strftime("%Y-%m-%d") for i in range((end - start).days + 1)]
        from_sid = int(sys.argv[3]) if len(sys.argv) > 3 else None
        to_sid = int(sys.argv[4]) if len(sys.argv) > 4 else None
    else:
        dates = [sys.argv[1]]
        from_sid = None
        to_sid = None

    return dates, from_sid, to_sid


def find_trains(cur, from_sid, to_sid):
    """Find all trains that cover from_station→to_station route."""
    if from_sid and to_sid:
        cur.execute("""
            SELECT DISTINCT tn.id, tn.name, tn.train_type, tn.seat_num
            FROM test1.train_number tn
            JOIN test1.train_number_detail a ON tn.id = a.train_number_id
            JOIN test1.train_number_detail b ON tn.id = b.train_number_id
            WHERE a.from_station_id = %s AND b.to_station_id = %s
              AND a.station_index <= b.station_index
            ORDER BY tn.id
        """, (from_sid, to_sid))
    else:
        # Get all trains (limited to first 100 for demo)
        cur.execute("""
            SELECT id, name, train_type, seat_num
            FROM test1.train_number
            ORDER BY id
            LIMIT 100
        """)
    return cur.fetchall()


def get_route(cur, train_id):
    """Get ordered station list and details for a train."""
    cur.execute("""
        SELECT from_station_id, to_station_id, station_index, money, relative_minute
        FROM test1.train_number_detail
        WHERE train_number_id = %s
        ORDER BY station_index
    """, (train_id,))
    rows = cur.fetchall()
    if not rows:
        return None, None, None

    # Build ordered station list
    stations = []
    seen = set()
    for r in rows:
        if r[0] not in seen:
            stations.append(r[0])
            seen.add(r[0])
    last_to = rows[-1][1]
    if last_to not in seen:
        stations.append(last_to)

    # Build station pairs and price map
    station_pairs = []
    price_map = {}
    for i in range(len(stations)):
        for j in range(i + 1, len(stations)):
            station_pairs.append((stations[i], stations[j]))

    # Map prices per segment (from_sid, to_sid) -> money
    for r in rows:
        price = float(r[3]) if r[3] and r[3] != '' else 150.00
        price_map[(r[0], r[1])] = price

    # Relative minutes per station (approximate departure time)
    time_map = {}
    for r in rows:
        time_map[r[0]] = r[4] if r[4] else 0
    time_map[stations[-1]] = rows[-1][4] + 30 if rows[-1][4] else len(stations) * 60

    return stations, station_pairs, price_map, time_map, rows


def generate_seats_for_train(cur, conn, train, dates, station_names):
    """Generate seat records for one train across all specified dates."""
    tid, name, train_type, seat_num_str = train
    seat_num = int(seat_num_str) if seat_num_str and int(seat_num_str) > 0 else 8

    route_data = get_route(cur, tid)
    if not route_data or not route_data[0]:
        return 0
    stations, station_pairs, price_map, time_map, details = route_data

    # Carriage count: use seat_num (default 8), but cap at 6 for demo data size
    num_carriages = min(seat_num, 6)

    db_name, tbl_name = get_db_table(tid)

    insert_sql = f"""INSERT INTO {db_name}.{tbl_name}
        (ticket, user_id, traveller_id, train_number_id, carriage_number, `row_number`,
         seat_number, seat_level, train_start, train_end, money, show_number, status,
         from_station_id, to_station_id)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)"""

    total = 0
    for ticket_date in dates:
        batch = []
        base_time = datetime.strptime(f"{ticket_date} 07:00:00", "%Y-%m-%d %H:%M:%S")

        for carriage in range(1, num_carriages + 1):
            # Seat level based on carriage
            if carriage == 1:
                seat_level = 3
            elif carriage == 2:
                seat_level = 2
            else:
                seat_level = 1

            for row_num in range(1, ROWS_PER_CAR + 1):
                for seat_num_val in range(1, SEATS_PER_ROW + 1):
                    for pair in station_pairs:
                        from_sid, to_sid = pair

                        # Money calculation
                        money = 150.00
                        # Find all segments between from_sid and to_sid
                        from_idx = stations.index(from_sid) if from_sid in stations else 0
                        to_idx = stations.index(to_sid) if to_sid in stations else len(stations) - 1
                        # Sum segment prices
                        total_money = 0.0
                        for k in range(from_idx, to_idx):
                            seg_key = (stations[k], stations[k + 1]) if k + 1 < len(stations) else (stations[k], stations[k])
                            seg_price = price_map.get(seg_key, 150.00)
                            # Also try by detail rows
                            for d in details:
                                if d[0] == stations[k] and d[1] == stations[k + 1] if k + 1 < len(stations) else False:
                                    seg_price = float(d[3]) if d[3] and d[3] != '' else 150.00
                                    break
                            total_money += seg_price
                        if total_money == 0:
                            total_money = 150.00

                        money = round(total_money * SEAT_LEVEL_MULT[seat_level], 2)

                        # Train times
                        dep_time = base_time + timedelta(minutes=time_map.get(from_sid, 0))
                        arr_time = base_time + timedelta(minutes=time_map.get(to_sid, time_map.get(from_sid, 0) + 60))

                        train_start = int(dep_time.timestamp())
                        train_end = arr_time.strftime('%Y-%m-%d %H:%M:%S')
                        show_number = f"{carriage:02d}{SEAT_LETTERS[seat_num_val]}"

                        batch.append((
                            ticket_date, 0, 0, tid, carriage, row_num,
                            seat_num_val, seat_level, train_start, train_end,
                            money, show_number, 1, from_sid, to_sid
                        ))

        if batch:
            try:
                cur.executemany(insert_sql, batch)
                conn.commit()
                total += len(batch)
            except Exception as e:
                print(f"  Error for train {name}({tid}) in {db_name}.{tbl_name}: {e}")
                conn.rollback()
                break

    return total


def main():
    dates, from_sid, to_sid = parse_args()

    conn = pymysql.connect(**MYSQL)
    cur = conn.cursor()

    # Get station names
    cur.execute("SELECT id, name FROM test1.train_station")
    station_names = {row[0]: row[1] for row in cur.fetchall()}

    from_name = station_names.get(from_sid, f"station_{from_sid}") if from_sid else "all"
    to_name = station_names.get(to_sid, f"station_{to_sid}") if to_sid else ""

    if from_sid and to_sid:
        print(f"Finding trains for {from_name}({from_sid}) → {to_name}({to_sid}) on {dates}")
    else:
        print(f"Generating seats for {len(dates)} dates from {dates[0]} to {dates[-1]}")

    trains = find_trains(cur, from_sid, to_sid)
    print(f"Found {len(trains)} trains")

    total_inserted = 0
    for i, train in enumerate(trains):
        tid, name, train_type, seat_num = train
        inserted = generate_seats_for_train(cur, conn, train, dates, station_names)
        if inserted > 0:
            station_pair_count = 0
            route = get_route(cur, tid)
            if route and route[1]:
                station_pair_count = len(route[1])
            print(f"  [{i+1}/{len(trains)}] {name}({tid}) type={train_type} -> {inserted} seats ({station_pair_count} pairs × {min(int(seat_num) if seat_num else 8, 6)} carriages)")
            total_inserted += inserted

    print(f"\nTotal: {total_inserted} seat records inserted")
    cur.close()
    conn.close()


if __name__ == "__main__":
    main()
