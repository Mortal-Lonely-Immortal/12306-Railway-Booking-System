package com.next.rag.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文档摄入服务（Ingest = 摄入/消化，把一份知识文档"吃"进向量库）
 *
 * RAG 的第一步：把知识文档切成小块 → 每块转成向量 → 存进向量库。
 *
 * 用 LangChain4j 后，流程简化为三条框架 API 的串联：
 *   1. DocumentSplitters.recursive 切块（自动按长度递归切，带重叠）
 *   2. embeddingModel.embed 向量化
 *   3. embeddingStore.add 存向量（每块一行，标题/分类存进 metadata JSONB）
 */
@Service
public class DocumentIngestService {

    /** 每个知识块的最大字符数 */
    private static final int CHUNK_SIZE = 500;

    /** 相邻块重叠的字符数（重叠保证跨块边界的信息不丢） */
    private static final int CHUNK_OVERLAP = 50;

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final DocumentSplitter splitter;

    public DocumentIngestService(EmbeddingModel embeddingModel,
                                 EmbeddingStore<TextSegment> embeddingStore) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.splitter = DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP);
    }

    /**
     * 摄入一份文档。
     *
     * 相比旧实现（documents + document_chunks 两张表 + 手动事务）：
     *   LangChain4j 用单表 embedding_store，每块独立一行，天然没有"文档和块分离"的原子性问题，
     *   所以这里不需要 @Transactional。
     *
     * @return 生成的 chunk 数量（前端展示"已切 N 块"）
     */
    public int ingest(String title, String category, String content) {
        // 把标题/分类塞进 metadata，检索命中时能带出来做来源标注
        Metadata metadata = new Metadata();
        metadata.put("title", title);
        metadata.put("category", category);

        // ① 切块：DocumentSplitter 会把 metadata 复制到每一个 chunk
        Document document = Document.from(content, metadata);
        List<TextSegment> segments = splitter.split(document);
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("文档内容为空，无法摄入");
        }

        // ②③ 逐块：向量化 → 存库
        for (TextSegment segment : segments) {
            Embedding embedding = embeddingModel.embed(segment).content();
            embeddingStore.add(embedding, segment);
        }
        return segments.size();
    }
}
