-- ============================================================
-- RAG 知识库表结构（PostgreSQL + pgvector）
-- 使用：docker exec -i next-postgres psql -U raguser -d rag < schema.sql
-- 依赖：infra/postgres-init/init.sql 已启用 vector 扩展
-- ============================================================

-- 1. 文档表：存原始知识文档（一份资料，可能切成很多块）
CREATE TABLE IF NOT EXISTS documents (
    id          SERIAL PRIMARY KEY,                 -- 自增主键
    title       VARCHAR(200) NOT NULL,              -- 文档标题，如"退改签规则"
    category    VARCHAR(50)  NOT NULL,              -- 分类：退改签/购票/实名制/学生票...
    content     TEXT         NOT NULL,              -- 原文全文
    created_at  TIMESTAMP DEFAULT NOW()
);

-- 2. 知识块表：切块后的片段 + 对应向量（RAG 检索的基本单位）
CREATE TABLE IF NOT EXISTS document_chunks (
    id          SERIAL PRIMARY KEY,
    document_id INT REFERENCES documents(id) ON DELETE CASCADE,  -- 属于哪份文档
    chunk_index INT NOT NULL,                       -- 该文档里第几块（保持顺序）
    content     TEXT NOT NULL,                      -- 这一块的内容
    embedding   vector(1024),                       -- 向量列，1024 = bge-large-zh 的维度
    created_at  TIMESTAMP DEFAULT NOW()
);

-- 3. 向量索引：HNSW 算法 + 余弦相似度，加速"找最相似的 top-k"
--    vector_cosine_ops 表示用余弦距离排序，语义检索最常用
CREATE INDEX IF NOT EXISTS idx_chunks_embedding
    ON document_chunks USING hnsw (embedding vector_cosine_ops);
