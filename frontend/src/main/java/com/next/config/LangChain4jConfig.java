package com.next.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * LangChain4j 的 Bean 装配（LangChain4j = Java 版的 LangChain，一套 LLM 编排框架）
 *
 * 为什么不用 spring-boot-starter？
 *   LangChain4j 官方的 spring-boot-starter 只支持 Spring Boot 3.x，
 *   而本项目是 Spring Boot 2.7.18（javax 命名空间），直接引 starter 会依赖冲突。
 *   所以这里只用 LangChain4j 的核心模块（不依赖 Spring 版本），像配普通 Bean 一样手动装配。
 *
 * 装配出三类对象（LangChain4j 的核心抽象）：
 *   1. ChatLanguageModel  —— 对话模型，接 DeepSeek（OpenAI 兼容接口），负责"生成文字/调用工具"
 *   2. EmbeddingModel      —— 向量模型，接 SiliconFlow（转发的 bge-large-zh），负责"文字→向量"
 *   3. EmbeddingStore      —— 向量库，接 PostgreSQL + pgvector，负责"存向量/按相似度检索"
 */
@Configuration
public class LangChain4jConfig {

    /** bge-large-zh-v1.5 的向量维度，必须和向量模型输出一致，否则 pgvector 建表会报错 */
    private static final int EMBEDDING_DIMENSION = 1024;

    // ---- DeepSeek 对话模型配置（复用 spring.ai.openai.* 这套键） ----
    @Value("${spring.ai.openai.api-key}")
    private String deepseekApiKey;

    @Value("${spring.ai.openai.base-url}")
    private String deepseekBaseUrl;

    @Value("${spring.ai.openai.chat.options.model}")
    private String chatModelName;

    // ---- SiliconFlow 向量模型配置 ----
    @Value("${siliconflow.api-key}")
    private String siliconflowApiKey;

    @Value("${siliconflow.base-url}")
    private String siliconflowBaseUrl;

    @Value("${siliconflow.embedding-model}")
    private String embeddingModelName;

    /**
     * 对话模型 Bean：OpenAiChatModel 是 LangChain4j 内置的 OpenAI 兼容客户端，
     * 把 baseUrl 指向 DeepSeek 就能复用（DeepSeek 的接口就是 OpenAI 兼容格式）。
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .baseUrl(deepseekBaseUrl)          // https://api.deepseek.com
                .apiKey(deepseekApiKey)
                .modelName(chatModelName)          // deepseek-chat
                .temperature(0.1)                  // 低温度，回答更稳定
                .build();
    }

    /**
     * 向量模型 Bean：OpenAiEmbeddingModel 同样指向 SiliconFlow（OpenAI 兼容）。
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        return OpenAiEmbeddingModel.builder()
                .baseUrl(siliconflowBaseUrl)       // https://api.siliconflow.cn/v1
                .apiKey(siliconflowApiKey)
                .modelName(embeddingModelName)     // BAAI/bge-large-zh-v1.5
                .build();
    }

    /**
     * 向量库 Bean：PgVectorEmbeddingStore 用一张 embedding_store 表存向量。
     *
     * 为什么用 datasourceBuilder 而不是 builder？
     *   builder 要手动填 host/port/database，datasourceBuilder 直接复用项目里已经配好的
     *   HikariCP 连接池（ragDataSource），连接复用、参数一致，也省去解析 JDBC URL。
     *
     * createTable(true) = 启动时若表不存在则自动建表（含 metadata JSONB 列）。
     * useIndex(false)    = 演示数据量小，不建向量索引（顺序扫描即可）；生产大数据才需要开 HNSW/IVFFlat。
     */
    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(
            @Qualifier("ragDataSource") DataSource ragDataSource) {
        return PgVectorEmbeddingStore.datasourceBuilder()
                .datasource(ragDataSource)
                .table("embedding_store")
                .dimension(EMBEDDING_DIMENSION)
                .useIndex(false)
                .createTable(true)
                .dropTableFirst(false)
                .build();
    }
}
