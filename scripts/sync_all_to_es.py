#!/usr/bin/env python3
"""
Bulk sync all train_numbers to ES index-station-number.

For each train_number:
  1. Read train_number_detail (ordered station stops)
  2. Enumerate all from→to station pairs
  3. Upsert into ES: doc ID = fromStationId_toStationId, source = {train_number: "G1,C7822,..."}

ES 7.x REST API: POST /index-station-number/_doc/{id} or PUT /index-station-number/_doc/{id}
"""

import pymysql
import requests
import json
import os
from collections import defaultdict

MYSQL = {"host": "127.0.0.1", "user": os.environ.get("MYSQL_USER", "root"), "password": os.environ.get("MYSQL_PASSWORD", ""), "charset": "utf8mb4"}
ES_URL = "http://localhost:9200"
INDEX = "index-station-number"

conn = pymysql.connect(**MYSQL)
cur = conn.cursor()

# Step 1: Get all train_numbers
cur.execute("SELECT id, name FROM test1.train_number ORDER BY id")
all_trains = cur.fetchall()
print(f"Total trains: {len(all_trains)}")

# Step 2: For each train, get details and compute station pairs
# station_pair_to_trains: key = "fromId_toId", value = set of train names
station_pair_to_trains = defaultdict(set)

for batch_start in range(0, len(all_trains), 500):
    batch = all_trains[batch_start:batch_start + 500]
    train_ids = [t[0] for t in batch]

    # Fetch details for this batch of trains
    placeholders = ','.join(['%s'] * len(train_ids))
    cur.execute(f"""
        SELECT train_number_id, from_station_id, to_station_id, station_index
        FROM test1.train_number_detail
        WHERE train_number_id IN ({placeholders})
        ORDER BY train_number_id, station_index
    """, train_ids)

    # Group details by train_number_id
    train_details = defaultdict(list)
    for row in cur.fetchall():
        train_details[row[0]].append((row[1], row[2], row[3]))  # (from_sid, to_sid, index)

    # Build station pairs for each train
    name_map = {t[0]: t[1] for t in batch}
    for tid in train_ids:
        details = train_details.get(tid, [])
        if not details:
            continue

        # Build ordered station list from detail rows
        stations = []
        seen = set()
        for d in details:
            if d[0] not in seen:
                stations.append(d[0])
                seen.add(d[0])
        # last station
        if details[-1][1] not in seen:
            stations.append(details[-1][1])

        train_name = name_map[tid]
        # Enumerate all station pairs (i < j only)
        for i in range(len(stations)):
            for j in range(i + 1, len(stations)):
                pair_key = f"{stations[i]}_{stations[j]}"
                station_pair_to_trains[pair_key].add(train_name)

    if batch_start % 2000 == 0:
        print(f"  Processed {batch_start}/{len(all_trains)} trains, {len(station_pair_to_trains)} station pairs so far")

print(f"Total station pairs: {len(station_pair_to_trains)}")

# Step 3: Bulk index into ES
# First clear existing index (optional: reset for clean state)
resp = requests.delete(f"{ES_URL}/{INDEX}")
print(f"Deleted old index: {resp.status_code}")

# Create index (ES 6.x compatible: include _doc type)
resp = requests.put(f"{ES_URL}/{INDEX}", json={
    "settings": {"number_of_shards": 1, "number_of_replicas": 0},
    "mappings": {
        "_doc": {
            "properties": {
                "train_number": {"type": "text", "fields": {"keyword": {"type": "keyword"}}}
            }
        }
    }
})
print(f"Created index: {resp.status_code}")

# Bulk index all pairs
BULK_SIZE = 1000
bulk_body = ""
count = 0

for pair_key, train_names in station_pair_to_trains.items():
    train_list = ",".join(sorted(train_names))

    action = json.dumps({"index": {"_index": INDEX, "_type": "_doc", "_id": pair_key}})
    doc = json.dumps({"train_number": train_list})
    bulk_body += action + "\n" + doc + "\n"
    count += 1

    if count % BULK_SIZE == 0:
        resp = requests.post(f"{ES_URL}/_bulk", data=bulk_body, headers={"Content-Type": "application/x-ndjson"})
        result = resp.json()
        if result.get("errors"):
            print(f"  Bulk error at {count}: {result}")
        bulk_body = ""
        print(f"  Indexed {count}/{len(station_pair_to_trains)} pairs")

# Final batch
if bulk_body:
    resp = requests.post(f"{ES_URL}/_bulk", data=bulk_body, headers={"Content-Type": "application/x-ndjson"})
    result = resp.json()
    if result.get("errors"):
        print(f"  Final bulk error: {result}")
    print(f"  Indexed {count}/{len(station_pair_to_trains)} pairs (final)")

# Refresh index
requests.post(f"{ES_URL}/{INDEX}/_refresh")
print(f"\nDone! Total indexed: {count} station pairs")

# Verify: check 三亚→东方
resp = requests.get(f"{ES_URL}/{INDEX}/_doc/1155_328")
if resp.status_code == 200:
    doc = resp.json()
    trains = doc["_source"]["train_number"]
    print(f"\n三亚→东方 trains: {trains}")
    print(f"Count: {len(trains.split(','))}")
else:
    print(f"\n三亚→东方: not found (status {resp.status_code})")

cur.close()
conn.close()
