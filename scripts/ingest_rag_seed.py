#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把 rag_seed_documents.json 里的知识文档逐条摄入 RAG 知识库。

用法（先启动 frontend 应用 :8081，且 PostgreSQL/pgvector 已启动、schema 已建）：
    python scripts/ingest_rag_seed.py

原理：读同目录下的 rag_seed_documents.json，逐条 POST 到
      http://localhost:8081/rag/ingest，由后端完成"切块→向量化→存 pgvector"。
      只用了 Python 标准库 urllib，无需安装任何第三方包。
"""
import json
import os
import sys
import urllib.request

# 后端服务地址（frontend 模块，默认 8081 端口）
BASE_URL = os.environ.get("RAG_BASE_URL", "http://localhost:8081")
INGEST_URL = BASE_URL + "/rag/ingest"

# 管理密钥：和 application.properties 里的 rag.admin-key 对应（保护 /rag/ingest 不被随便调用）
ADMIN_KEY = os.environ.get("RAG_ADMIN_KEY", "rag-admin-123456")

# 脚本所在目录（用于定位 json 文件，保证在任何目录下运行都能找到）
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
SEED_FILE = os.path.join(SCRIPT_DIR, "rag_seed_documents.json")


def ingest_one(title, category, content):
    """把一篇文档 POST 到 /rag/ingest，打印结果。"""
    payload = json.dumps(
        {"title": title, "category": category, "content": content},
        ensure_ascii=False,
    ).encode("utf-8")

    req = urllib.request.Request(
        INGEST_URL,
        data=payload,
        headers={
            "Content-Type": "application/json; charset=utf-8",
            "X-Admin-Key": ADMIN_KEY,
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            result = json.loads(resp.read().decode("utf-8"))
    except Exception as e:  # 网络错误 / 服务未启动 / 接口报错，统一兜住并提示
        print(f"[失败] {title}: {e}")
        return False

    if result.get("ret"):
        chunk_count = result.get("data", {}).get("chunkCount")
        print(f"[成功] {title}（{category}）→ 切成 {chunk_count} 块")
        return True
    else:
        print(f"[失败] {title}: {result.get('msg')}")
        return False


def main():
    if not os.path.exists(SEED_FILE):
        print(f"找不到种子文件：{SEED_FILE}")
        sys.exit(1)

    with open(SEED_FILE, "r", encoding="utf-8") as f:
        documents = json.load(f)

    success = 0
    for doc in documents:
        if ingest_one(doc["title"], doc["category"], doc["content"]):
            success += 1

    print(f"\n摄入完成：{success}/{len(documents)} 篇成功")


if __name__ == "__main__":
    main()
