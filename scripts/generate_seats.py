#!/usr/bin/env python3
"""Generate seat data for demo trains and insert into sharded train_seat tables."""

import pymysql
import os
from datetime import datetime, timedelta

MYSQL = {"host": "127.0.0.1", "user": os.environ.get("MYSQL_USER", "root"), "password": os.environ.get("MYSQL_PASSWORD", ""), "charset": "utf8mb4"}

# Sharding rules
def db_index(train_number_id):
    r = train_number_id % 5
    return r if r != 0 else 5

def table_index(train_number_id):
    r = train_number_id % 10
    return r if r != 0 else 10

def get_db_table(train_number_id):
    return f"db_seat_{db_index(train_number_id)}", f"train_seat_{table_index(train_number_id)}"

# Connect
conn = pymysql.connect(**MYSQL)
cur = conn.cursor()

# Get station names for display
cur.execute("SELECT id, name FROM test1.train_station")
station_names = {row[0]: row[1] for row in cur.fetchall()}

# Get train_number_detail for selected trains
TRAIN_IDS = [524, 766, 8]  # G1, G2, G3
print(f"Generating seats for trains: {TRAIN_IDS}")

train_details = {}
for tid in TRAIN_IDS:
    cur.execute("""
        SELECT d.train_number_id, d.from_station_id, d.to_station_id,
               d.station_index, d.money, d.relative_minute, d.wait_minute
        FROM test1.train_number_detail d
        WHERE d.train_number_id = %s ORDER BY d.station_index
    """, (tid,))
    rows = cur.fetchall()
    if rows:
        train_details[tid] = rows
        # Enumerate station pairs
        stations = list(set([r[1] for r in rows] + [r[2] for r in rows]))
        stations.sort(key=lambda s: next(i for i, r in enumerate(rows) if r[1] == s))
        if len(stations) == 0:
            # fallback
            pass

# Seat layout: carriages × rows × seats_per_row
carriages = list(range(1, 4))      # 3 carriages
rows_per_car = list(range(1, 6))   # 5 rows per carriage
seats_per_row = list(range(1, 6))  # 5 seats per row (A=1, B=2, C=3, D=4, F=5)
seat_letters = {1: 'A', 2: 'B', 3: 'C', 4: 'D', 5: 'F'}
TICKET_DATE = "2026-06-12"

total_inserted = 0

for tid, details in train_details.items():
    # Build ordered station list from detail rows
    station_order = []
    seen = set()
    for d in details:
        if d[1] not in seen:        # from_station_id
            station_order.append(d[1])
            seen.add(d[1])
    # last station
    last_d = details[-1]
    if last_d[2] not in seen:
        station_order.append(last_d[2])

    # Station pairs: for each i..j where i <= j
    station_pairs = []
    for i in range(len(station_order)):
        for j in range(i, len(station_order)):
            if i == j:  # same station, skip (can't buy same station ticket)
                continue
            station_pairs.append((station_order[i], station_order[j]))

    db_name, tbl_name = get_db_table(tid)

    # Get prices per segment
    price_map = {}
    for d in details:
        price_map[(d[1], d[2])] = float(d[4]) if d[4] and d[4] != '' else 150.00

    # Generate seats
    insert_sql = f"""INSERT INTO {db_name}.{tbl_name}
        (ticket, user_id, traveller_id, train_number_id, carriage_number, `row_number`,
         seat_number, seat_level, train_start, train_end, money, show_number, status,
         from_station_id, to_station_id)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)"""

    batch = []
    for carriage in carriages:
        for row_num in rows_per_car:
            for seat_num in seats_per_row:
                for pair in station_pairs:
                    from_sid, to_sid = pair

                    # seat_level: 1=二等座, 2=一等座, 3=商务座 (based on carriage)
                    if carriage == 1:
                        seat_level = 3  # business class
                    elif carriage == 2:
                        seat_level = 2  # first class
                    else:
                        seat_level = 1  # second class

                    # money based on segment
                    money = price_map.get((from_sid, to_sid), 150.00)
                    # scale by seat level
                    money *= {1: 1.0, 2: 1.5, 3: 2.5}[seat_level]

                    # train_start: approximate as epoch
                    base_time = datetime(2026, 6, 12, 7, 0, 0)  # 7:00 AM
                    from_idx = station_order.index(from_sid)
                    to_idx = station_order.index(to_sid)
                    # Add relative minutes for departure
                    dep_time = base_time + timedelta(minutes=details[from_idx][5] if from_idx < len(details) else from_idx * 60)
                    arr_time = base_time + timedelta(minutes=details[to_idx - 1][5] if to_idx - 1 < len(details) else to_idx * 60)

                    train_start = int(dep_time.timestamp())
                    train_end = arr_time.strftime('%Y-%m-%d %H:%M:%S')

                    # show_number: e.g. "01A" (carriage number + seat letter)
                    show_number = f"{carriage:02d}{seat_letters[seat_num]}"

                    batch.append((
                        TICKET_DATE,    # ticket
                        0,              # user_id (not sold yet)
                        0,              # traveller_id
                        tid,            # train_number_id
                        carriage,       # carriage_number
                        row_num,        # row_number
                        seat_num,       # seat_number
                        seat_level,     # seat_level
                        train_start,    # train_start (unix timestamp int)
                        train_end,      # train_end (datetime string)
                        round(money, 2), # money
                        show_number,    # show_number
                        1,              # status: 1 = available
                        from_sid,       # from_station_id
                        to_sid          # to_station_id
                    ))

    print(f"Train {tid} ({tbl_name}): {len(batch)} seat records, station pairs: {station_pairs}")

    # Batch insert
    try:
        cur.executemany(insert_sql, batch)
        conn.commit()
        total_inserted += len(batch)
        print(f"  Inserted {len(batch)} records into {db_name}.{tbl_name}")
    except Exception as e:
        print(f"  Error inserting into {db_name}.{tbl_name}: {e}")
        conn.rollback()

print(f"\nTotal: {total_inserted} seat records inserted across all tables")
cur.close()
conn.close()
