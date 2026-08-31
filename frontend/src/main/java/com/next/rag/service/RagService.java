package com.next.rag.service;

import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 问答服务（RAG = Retrieval-Augmented Generation = 检索增强生成）
 *
 * 这是 RAG 的"后半段"：拿到用户问题 → 检索最相关的知识块 → 把知识块塞进提示词 → 让 LLM 生成答案。
 * 前半段（把文档转成向量存库）在 DocumentIngestService 里。
 *
 * 用 LangChain4j 后，检索和生成都走框架的抽象，不再手写 SQL 和 RestTemplate：
 *   检索：embeddingModel.embed(query) 转向量 → embeddingStore.findRelevant 找 top-k 相似块
 *   生成：chatLanguageModel.generate(messages) 直接出答案
 */
@Service
public class RagService {

    /** 检索时返回多少个最相关的知识块（top-k 里的 k） */
    private static final int TOP_K = 4;

    /** 相似度阈值：低于这个分数的块认为不相关，不喂给 LLM，避免噪音 */
    private static final double SIMILARITY_THRESHOLD = 0.35;

    private static final String SYSTEM_PROMPT =
            "你是12306智能客服助手。请根据下面提供的参考资料回答用户问题。\n" +
            "规则：\n" +
            "1. 只使用参考资料中的信息回答，资料中没有的内容一律回答\"抱歉，资料中未找到相关信息\"，严禁编造\n" +
            "2. 回答简洁、准确、口语化，用中文\n" +
            "3. 不要输出 markdown 表格和 emoji\n" +
            "4. 如果参考资料有多条相关规则，综合整理后回答";

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ChatLanguageModel chatLanguageModel;

    public RagService(EmbeddingModel embeddingModel,
                      EmbeddingStore<TextSegment> embeddingStore,
                      ChatLanguageModel chatLanguageModel) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * RAG 问答（对外唯一入口，供 /rag/chat 调用）
     */
    public String answer(String query) {
        List<EmbeddingMatch<TextSegment>> matches = retrieve(query, TOP_K);
        if (matches.isEmpty()) {
            return "抱歉，知识库中暂时没有找到与您问题相关的资料。";
        }

        // 拼提示词：检索到的知识块 + 用户问题一起发给 LLM
        List<ChatMessage> messages = buildMessages(query, matches);

        // 生成：LLM 综合资料输出最终答案
        return chatLanguageModel.generate(messages).content().text();
    }

    /**
     * 检索（retrieve）：query 向量化 → 余弦相似度 top-k。
     *
     * findRelevant 的三个参数：参考向量、取前几条、最低相似度阈值。
     * 底层由 PgVectorEmbeddingStore 转成 pgvector 的 <=> 余弦距离查询。
     */
    public List<EmbeddingMatch<TextSegment>> retrieve(String query, int topK) {
        Embedding queryEmbedding = embeddingModel.embed(TextSegment.from(query)).content();
        return embeddingStore.findRelevant(queryEmbedding, topK, SIMILARITY_THRESHOLD);
    }

    /**
     * 把检索结果格式化成带来源标注的文本（供 Agent 的 searchKnowledge 工具使用）。
     *
     * 返回"片段"而不是"最终答案"，是因为工具的职责是"查资料"，
     * 最终回答交给 LLM 综合这些片段来生成。
     */
    public String retrieveAsText(String query, int topK) {
        List<EmbeddingMatch<TextSegment>> matches = retrieve(query, topK);
        if (matches.isEmpty()) {
            return "知识库中未检索到相关信息";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < matches.size(); i++) {
            TextSegment segment = matches.get(i).embedded();
            Metadata metadata = segment.metadata();
            sb.append("【资料").append(i + 1).append("】（来源：")
              .append(metadata.getString("title")).append(" / ")
              .append(metadata.getString("category")).append("）\n")
              .append(segment.text()).append("\n\n");
        }
        return sb.toString();
    }

    /**
     * 组装发给 LLM 的消息（system 提示词 + 带资料的 user 消息）。
     */
    private List<ChatMessage> buildMessages(String query, List<EmbeddingMatch<TextSegment>> matches) {
        List<ChatMessage> messages = new ArrayList<>();

        messages.add(SystemMessage.from(SYSTEM_PROMPT));

        StringBuilder userContent = new StringBuilder();
        userContent.append("参考资料：\n");
        for (int i = 0; i < matches.size(); i++) {
            TextSegment segment = matches.get(i).embedded();
            Metadata metadata = segment.metadata();
            userContent.append("【资料").append(i + 1).append("】")
                    .append("（来源：").append(metadata.getString("title")).append(" / ")
                    .append(metadata.getString("category")).append("）\n")
                    .append(segment.text()).append("\n\n");
        }
        userContent.append("用户问题：").append(query);

        messages.add(UserMessage.from(userContent.toString()));
        return messages;
    }
}
