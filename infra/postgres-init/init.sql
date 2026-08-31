-- 首次启动（postgres-data 卷为空）时自动执行
-- 在 rag 库启用 pgvector 的 vector 扩展
CREATE EXTENSION IF NOT EXISTS vector;
