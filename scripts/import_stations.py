#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从 12306 官方接口拉取全国车站数据，生成 SQL 导入文件
输出：train_city.sql + train_station.sql

数据源：https://kyfw.12306.cn/otn/resources/js/framework/station_name.js
该文件包含全国约 3000+ 火车站，格式：(首字母拼音|站名|电报码|全拼|拼音码|编号)
"""

import requests
import re

URL = "https://kyfw.12306.cn/otn/resources/js/framework/station_name.js"

# ========== 1. 下载 station_name.js ==========
headers = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
}
resp = requests.get(URL, headers=headers, timeout=30)
resp.encoding = "utf-8"

# ========== 2. 解析车站数据 ==========
# 文件内容格式：var station_names ='@bjb|北京北|VAP|beijingbei|bjb|0@...'
match = re.search(r"var station_names\s*=\s*'(.*?)'", resp.text, re.DOTALL)
if not match:
    print("解析失败：未找到 station_names 变量")
    exit(1)

raw = match.group(1)
stations = []

for item in raw.split("@"):
    if not item.strip():
        continue
    parts = item.strip().split("|")
    if len(parts) >= 6:
        stations.append({
            "pinyin_short": parts[0],  # 首字母拼音，如 bjb
            "name":         parts[1],  # 站名，如 北京北
            "telegraph":    parts[2],  # 电报码，如 VAP
            "pinyin_full":  parts[3],  # 全拼，如 beijingbei
            "pinyin_code":  parts[4],  # 拼音码
            "code":         parts[5],  # 编号
        })

print(f"共解析到 {len(stations)} 个车站")

# ========== 3. 提取城市（按站名前两字分组） ==========
city_map = {}   # city_name -> [station_names]
city_id = 1

for s in stations:
    # 城市名取站名前两个中文字符（如"北京北"→"北京"，"上海虹桥"→"上海"）
    # 对于少数例外（如"格尔木"三个字城市），取去掉常见后缀的部分
    name = s["name"]
    # 去掉常见后缀：北/南/东/西/站
    city = re.sub(r"[北南东西]$|站$", "", name)
    # 如果去掉后缀后只剩一个字，保留原站名
    if len(city) < 2:
        city = name
    # 取前两个字作为城市
    city = city[:2]
    if city not in city_map:
        city_map[city] = []
    city_map[city].append(s["name"])

# 给城市编号
city_ids = {}
city_id = 1
for city in sorted(city_map.keys()):
    city_ids[city] = city_id
    city_id += 1

print(f"共提取到 {len(city_ids)} 个城市")

# ========== 4. 生成 SQL ==========
city_sql_lines = ["-- train_city 城市表", "USE test1;\n", "TRUNCATE TABLE train_city;\n"]
station_sql_lines = ["-- train_station 车站表", "USE test1;\n", "TRUNCATE TABLE train_station;\n"]

for city, cid in sorted(city_ids.items(), key=lambda x: x[1]):
    city_sql_lines.append(f"INSERT INTO train_city (id, name) VALUES ({cid}, '{city}');")

station_id = 1
for s in stations:
    name = s["name"]
    city = re.sub(r"[北南东西]$|站$", "", name)
    if len(city) < 2:
        city = name
    city = city[:2]
    cid = city_ids.get(city, 1)
    station_sql_lines.append(
        f"INSERT INTO train_station (id, name, city_id) VALUES ({station_id}, '{name}', {cid});"
    )
    station_id += 1

# ========== 5. 写入文件 ==========
import os
script_dir = os.path.dirname(os.path.abspath(__file__))
project_root = os.path.dirname(script_dir)
output_dir = os.path.join(project_root, "backend", "src", "main", "resources", "db")
os.makedirs(output_dir, exist_ok=True)

city_file = os.path.join(output_dir, "data_train_city.sql")
station_file = os.path.join(output_dir, "data_train_station.sql")

with open(city_file, "w", encoding="utf-8") as f:
    f.write("\n".join(city_sql_lines))

with open(station_file, "w", encoding="utf-8") as f:
    f.write("\n".join(station_sql_lines))

print(f"\n已生成：")
print(f"  {city_file}  ({len(city_ids)} 条城市)")
print(f"  {station_file}  ({len(stations)} 条车站)")
print(f"\n导入方式：mysql -u root -p test1 < {city_file}")
print(f"          mysql -u root -p test1 < {station_file}")
