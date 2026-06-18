#!/usr/bin/env python3
"""
Prime Redis using raw sockets (avoids redis-py version compatibility issues).

Usage:
  python prime_redis_raw.py 2026-06-18 1155 328
"""

import pymysql
import json
import socket
import sys
import os
from collections import defaultdict

MYSQL = {"host": "127.0.0.1", "user": os.environ.get("MYSQL_USER", "root"), "password": os.environ.get("MYSQL_PASSWORD", ""), "charset": "utf8mb4"}
REDIS_HOST = "127.0.0.1"
REDIS_PORT = 6379


def redis_command(*args):
    """Send a Redis command via raw TCP and return the response."""
    parts = [f"*{len(args)}\r\n"]
    for arg in args:
        arg_str = str(arg)
        parts.append(f"${len(arg_str.encode('utf-8'))}\r\n{arg_str}\r\n")
    return "".join(parts)


def redis_pipeline(commands):
    """Build a pipeline of Redis commands as a single string."""
    return "".join(commands)


def send_redis(commands_str):
    """Send commands to Redis and read responses."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    sock.settimeout(10)
    sock.connect((REDIS_HOST, REDIS_PORT))
    sock.sendall(commands_str.encode('utf-8'))

    # Read responses - count commands to know how many responses to expect
    responses = []
    # For pipeline mode, read all responses
    data = b""
    while True:
        try:
            chunk = sock.recv(4096)
            if not chunk:
                break
            data += chunk
        except socket.timeout:
            break
    sock.close()
    return data.decode('utf-8', errors='replace')


def main():
    if len(sys.argv) < 2:
        print("Usage: python prime_redis_raw.py DATE [from_station_id to_station_id]")
        sys.exit(1)

    date = sys.argv[1]
    from_sid = int(sys.argv[2]) if len(sys.argv) > 2 else None
    to_sid = int(sys.argv[3]) if len(sys.argv) > 3 else None

    conn = pymysql.connect(**MYSQL)
    cur = conn.cursor()

    # Find trains covering the route
    if from_sid and to_sid:
        cur.execute("""
            SELECT DISTINCT tn.id, tn.name
            FROM test1.train_number tn
            JOIN test1.train_number_detail a ON tn.id = a.train_number_id
            JOIN test1.train_number_detail b ON tn.id = b.train_number_id
            WHERE a.from_station_id = %s AND b.to_station_id = %s
              AND a.station_index <= b.station_index
            ORDER BY tn.id
        """, (from_sid, to_sid))
    else:
        cur.execute("SELECT id, name FROM test1.train_number ORDER BY id LIMIT 100")

    trains = cur.fetchall()
    print(f"Priming Redis for {len(trains)} trains, date={date}")

    def db_idx(tid):
        r = tid % 5
        return r if r != 0 else 5

    def tbl_idx(tid):
        r = tid % 10
        return r if r != 0 else 10

    all_commands = []
    total_details = 0
    total_counts = 0

    for i, (tid, name) in enumerate(trains):
        # Step 1: Get and cache train_number_detail
        cur.execute("""
            SELECT train_number_id, from_station_id, from_city_id,
                   to_station_id, to_city_id, station_index,
                   relative_minute, wait_minute, money
            FROM test1.train_number_detail
            WHERE train_number_id = %s
            ORDER BY station_index
        """, (tid,))
        details = cur.fetchall()

        if not details:
            continue

        # Build detail JSON
        detail_list = []
        for d in details:
            detail_list.append({
                "id": d[0],
                "trainNumberId": d[0],
                "fromStationId": d[1],
                "fromCityId": d[2],
                "toStationId": d[3],
                "toCityId": d[4],
                "stationIndex": d[5],
                "relativeMinute": d[6],
                "waitMinute": d[7],
                "money": str(d[8]) if d[8] else ""
            })

        detail_json = json.dumps(detail_list, ensure_ascii=False)
        all_commands.append(redis_command("SET", f"TN_{name}", detail_json))
        total_details += 1

        # Step 2: Get seat counts per station pair
        db_name = f"db_seat_{db_idx(tid)}"
        tbl_name = f"train_seat_{tbl_idx(tid)}"

        try:
            cur.execute(f"""
                SELECT from_station_id, to_station_id, COUNT(*) as cnt
                FROM {db_name}.{tbl_name}
                WHERE train_number_id = %s AND ticket = %s AND status = 1
                GROUP BY from_station_id, to_station_id
            """, (tid, date))
        except Exception as e:
            print(f"  Skip {name}({tid}): {e}")
            continue

        seat_counts = cur.fetchall()
        if not seat_counts:
            continue

        redis_key = f"{name}_{date}_Count"
        for from_s, to_s, cnt in seat_counts:
            all_commands.append(redis_command("HSET", redis_key, f"{from_s}_{to_s}", str(cnt)))
            total_counts += 1

        if (i + 1) % 10 == 0:
            print(f"  [{i+1}/{len(trains)}] {name}({tid}) → {len(detail_list)} segments, {len(seat_counts)} count pairs")

    print(f"\nSending {len(all_commands)} commands to Redis...")

    # Send in batches of 500 commands
    BATCH = 500
    for b in range(0, len(all_commands), BATCH):
        batch_cmds = "".join(all_commands[b:b + BATCH])
        resp = send_redis(batch_cmds)
        if b % 5000 == 0:
            print(f"  Sent {b}/{len(all_commands)} commands")

    print(f"\nDone! {total_details} TN_ keys, {total_counts} HSET fields")

    # Verify first train
    if trains:
        verify_name = trains[0][1]
        cmds = redis_command("GET", f"TN_{verify_name}")
        resp = send_redis(cmds)
        if resp and len(resp) > 10:
            print(f"  TN_{verify_name}: OK ({len(resp)} bytes)")
        else:
            print(f"  TN_{verify_name}: FAILED ({resp!r})")

        if from_sid and to_sid:
            cmds = redis_command("HGET", f"{verify_name}_{date}_Count", f"{from_sid}_{to_sid}")
            resp = send_redis(cmds)
            print(f"  {verify_name}_{date}_Count HGET {from_sid}_{to_sid} = {resp.strip()}")

    cur.close()
    conn.close()


if __name__ == "__main__":
    main()
