package com.next.service;

import com.next.rag.service.RagService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

/**
 * RAG 检索工具（作为 Agent 的一个 Function Calling 工具）
 *
 * 这是"RAG as a Tool"模式：把知识库检索包装成一个 @Tool 方法，
 * LLM 判断用户问的是规则/政策类问题时，会主动调用 searchKnowledge 去查知识库，
 * 而不是让 LLM 凭空回答。工具只负责"查资料"，最终回答还是 LLM 综合资料生成。
 */
@Component
public class RagTools {

    private final RagService ragService;

    public RagTools(RagService ragService) {
        this.ragService = ragService;
    }

    /**
     * 检索铁路知识库，返回相关片段原文（交给 LLM 综合成答案）。
     *
     * @param query 用户要查的问题，如"学生票有什么优惠"
     */
    @Tool("检索铁路知识库，回答退改签、学生票、儿童票、实名制等规则/政策类问题")
    public String searchKnowledge(@P("要检索的问题，如'学生票有什么优惠'") String query) {
        return ragService.retrieveAsText(query, 4);
    }
}
