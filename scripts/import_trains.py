#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从 RailRhythm12306 的 train_list JSON 解析车次数据，生成 SQL 导入文件。

数据源：/tmp/rail_rhythm/train_data/train_list20250606.json（最新）
输出：
  - data_train_number.sql      train_number 表
  - data_train_number_detail.sql  train_number_detail 表（经停站 + 票价）

JSON 结构（每个 key 是一个车次，value 是该车次的经停站数组）：
{
  "24000000G10K": [
    {
      "station_train_code": "G1",       // 车次名
      "train_class_name": "高速",        // 车型类别
      "start_station_name": "北京南",    // 始发站
      "end_station_name": "上海",        // 终点站
      "station_name": "北京南",          // 本站名
      "station_no": "01",               // 站序
      "start_time": "07:00",            // 出发时间
      "arrive_time": "----",            // 到达时间（首站为 ----）
      "stop_time": 0,                   // 停留分钟
      "running_time": "00:00",         // 从始发站到本站的运行时间
      "service_type": "1",             // 服务类型
      "is_start": "Y"                  // 是否始发站
    }, ...
  ]
}
"""

import json
import os
import re
import mysql.connector
import sys

# ========== 配置 ==========
MYSQL_CONFIG = {
    "host": "localhost",
    "port": 3306,
    "user": os.environ.get("MYSQL_USER", "root"),
    "password": os.environ.get("MYSQL_PASSWORD", ""),
    "database": "test1",
    "charset": "utf8mb4",
}

JSON_DIR = r"C:\Users\cbr\AppData\Local\Temp\rail_rhythm\train_data"
LATEST_DATE = "20250606"  # 使用最新的数据
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(SCRIPT_DIR)
OUTPUT_DIR = os.path.join(PROJECT_ROOT, "backend", "src", "main", "resources", "db")

# 车型映射：12306 train_class_name → 车型代号
TRAIN_TYPE_MAP = {
    "高速": ("高速", 1, 8),     # train_type, type_code, default_seat_num
    "动车": ("动车", 2, 8),
    "城际": ("城际", 2, 8),
    "特快": ("特快", 3, 18),
    "快速": ("普快", 4, 18),
    "普快": ("普快", 4, 18),
    "直特": ("特快", 3, 18),
    "临客": ("普快", 4, 18),
    "其它": ("普快", 4, 18),
}


def time_to_minutes(t):
    """将 HH:MM 或 ---- 转为分钟数。---- 表示无到达/出发时间，返回 None"""
    if not t or t == "----":
        return None
    parts = t.split(":")
    return int(parts[0]) * 60 + int(parts[1])


def parse_running_time(rt):
    """将运行时间 HH:MM 转为分钟数"""
    if not rt or rt == "----":
        return 0
    parts = rt.split(":")
    return int(parts[0]) * 60 + int(parts[1])


def main():
    # ========== 1. 加载 JSON ==========
    json_file = os.path.join(JSON_DIR, f"train_list{LATEST_DATE}.json")
    if not os.path.exists(json_file):
        # 尝试找最新的文件
        files = sorted([f for f in os.listdir(JSON_DIR) if f.startswith("train_list") and f.endswith(".json")])
        if not files:
            print("未找到 train_list JSON 文件")
            print(f"请先将 RailRhythm12306 克隆到 {JSON_DIR}")
            sys.exit(1)
        json_file = os.path.join(JSON_DIR, files[-1])
        print(f"使用最新文件: {files[-1]}")

    print(f"加载 JSON: {json_file}")
    with open(json_file, "r", encoding="utf-8") as f:
        data = json.load(f)

    print(f"共 {len(data)} 个车次待处理")

    # ========== 2. 连接 MySQL 加载车站/城市映射 ==========
    conn = mysql.connector.connect(**MYSQL_CONFIG)
    cursor = conn.cursor(dictionary=True)

    cursor.execute("SELECT id, name, city_id FROM train_station")
    station_rows = cursor.fetchall()
    station_map = {row["name"]: (row["id"], row["city_id"]) for row in station_rows}
    print(f"已加载 {len(station_map)} 个车站映射")

    cursor.execute("SELECT id, name FROM train_city")
    city_rows = cursor.fetchall()
    city_name_to_id = {row["name"]: row["id"] for row in city_rows}

    # ========== 3. 解析车次数据 ==========
    train_number_id = 1
    detail_id = 1
    skipped_stations = set()    # 记录匹配不到的车站
    train_number_rows = []
    detail_rows = []

    # 去重——同一个车次名可能对应多个 train_no（如不同日期），只取第一个
    seen_names = set()

    for train_no, stops in data.items():
        if not isinstance(stops, list) or len(stops) < 2:
            continue

        # 提取车次名（station_train_code，如 "G1"）
        name = stops[0].get("station_train_code", "")
        if not name:
            continue

        if name in seen_names:
            continue
        seen_names.add(name)

        # 车型
        train_class = stops[0].get("train_class_name", "高速")
        train_type_info = TRAIN_TYPE_MAP.get(train_class, ("高速", 1, 8))
        train_type_name, type_code, seat_num = train_type_info

        # 始发站和终点站
        start_name = stops[0].get("start_station_name", "")
        end_name = stops[0].get("end_station_name", "")
        # 实际的第一个站和最后一个站
        first_stop_name = stops[0].get("station_name", start_name)
        last_stop_name = stops[-1].get("station_name", end_name)

        # 匹配车站 ID
        start_info = station_map.get(start_name)
        end_info = station_map.get(end_name)
        first_info = station_map.get(first_stop_name)
        last_info = station_map.get(last_stop_name)

        if not start_info:
            skipped_stations.add(start_name)
        if not end_info:
            skipped_stations.add(end_name)

        from_station_id = start_info[0] if start_info else first_info[0] if first_info else 0
        from_city_id = start_info[1] if start_info else first_info[1] if first_info else 0
        to_station_id = end_info[0] if end_info else last_info[0] if last_info else 0
        to_city_id = end_info[1] if end_info else last_info[1] if last_info else 0

        # train_number 行
        train_number_rows.append(
            f"INSERT INTO train_number (id, name, from_station_id, from_city_id, "
            f"to_station_id, to_city_id, train_type, type, seat_num) VALUES "
            f"({train_number_id}, '{name}', {from_station_id}, {from_city_id}, "
            f"{to_station_id}, {to_city_id}, '{train_type_name}', {type_code}, {seat_num});"
        )

        # 解析每个经停站
        last_relative = 0
        for idx, stop in enumerate(stops):
            station_name = stop.get("station_name", "")
            info = station_map.get(station_name)
            if not info:
                skipped_stations.add(station_name)
                continue
            sid = info[0]
            cid = info[1]

            station_index = idx  # 0-based
            wait_minute = stop.get("stop_time", 0)
            if isinstance(wait_minute, str) and wait_minute == "--":
                wait_minute = 0

            # 用 running_time 算 relative_minute
            running_time = stop.get("running_time", "00:00")
            relative_minute = parse_running_time(running_time)

            money = stop.get("price", "")
            if not money:
                # 如果没有 price 字段，设空字符串
                money = ""

            detail_rows.append(
                f"INSERT INTO train_number_detail (id, train_number_id, from_station_id, "
                f"from_city_id, to_station_id, to_city_id, station_index, "
                f"relative_minute, wait_minute, money) VALUES "
                f"({detail_id}, {train_number_id}, {sid}, {cid}, {sid}, {cid}, "
                f"{station_index}, {relative_minute}, {wait_minute}, '{money}');"
            )
            detail_id += 1

        train_number_id += 1

        if train_number_id % 2000 == 0:
            print(f"  已处理 {train_number_id} 个车次...")

    cursor.close()
    conn.close()

    print(f"\n处理完成：{train_number_id - 1} 个车次，{detail_id - 1} 条经停记录")
    if skipped_stations:
        print(f"未匹配的车站 ({len(skipped_stations)} 个): {sorted(list(skipped_stations))[:20]}...")

    # ========== 4. 写入 SQL 文件 ==========
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    tn_file = os.path.join(OUTPUT_DIR, "data_train_number.sql")
    tnd_file = os.path.join(OUTPUT_DIR, "data_train_number_detail.sql")

    with open(tn_file, "w", encoding="utf-8") as f:
        f.write("-- train_number 车次表\n")
        f.write("USE test1;\n\n")
        f.write("SET FOREIGN_KEY_CHECKS = 0;\n")
        f.write("TRUNCATE TABLE train_number;\n")
        f.write("SET FOREIGN_KEY_CHECKS = 1;\n\n")
        f.write("\n".join(train_number_rows))
        f.write("\n")

    with open(tnd_file, "w", encoding="utf-8") as f:
        f.write("-- train_number_detail 经停站详情表\n")
        f.write("USE test1;\n\n")
        f.write("SET FOREIGN_KEY_CHECKS = 0;\n")
        f.write("TRUNCATE TABLE train_number_detail;\n")
        f.write("SET FOREIGN_KEY_CHECKS = 1;\n\n")
        f.write("\n".join(detail_rows))
        f.write("\n")

    print(f"\n已生成：")
    print(f"  {tn_file}  ({train_number_id - 1} 条)")
    print(f"  {tnd_file}  ({detail_id - 1} 条)")
    print(f"\n导入方式：")
    print(f'  mysql -u $MYSQL_USER -p$MYSQL_PASSWORD --default-character-set=utf8mb4 test1 < "{tn_file}"')
    print(f'  mysql -u $MYSQL_USER -p$MYSQL_PASSWORD --default-character-set=utf8mb4 test1 < "{tnd_file}"')


if __name__ == "__main__":
    main()
