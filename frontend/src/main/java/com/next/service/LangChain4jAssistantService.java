package com.next.service;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LangChain4j 版 AI 助手服务（替换掉手写的 DeepSeekFunctionCallingService）
 *
 * 对比手写版：手写版要自己拼 messages、循环解析 tool_calls、手工回填 tool 结果；
 * 这里全部交给 AiServices —— 它内部自动完成 Function Calling 的多轮循环。
 *
 * 多会话隔离：AiServices 在 build 时绑定了 ChatMemory（对话记忆），
 * 所以每个 sessionId 建一个独立的 Assistant 实例 + 独立的记忆，互不串话。
 */
@Service
public class LangChain4jAssistantService {

    private static final String SYSTEM_PROMPT =
            "您是12306智能助手。\n" +
            "职责：\n" +
            "1. 订票操作：查车次、查余票、下单订票、查看乘车人、查订单、取消订单\n" +
            "2. 规则咨询：回答退改签、学生票、儿童票、实名制等铁路规则/政策类问题\n" +
            "规则：\n" +
            "1. 用户要求订票时直接调用 bookTicket，不要反复确认\n" +
            "2. 信息不全时一句话追问，不要列举选项\n" +
            "3. 订票/查票类回复极简：只说车次、余票、价格、订单号，不用表格、emoji、markdown\n" +
            "4. 遇到规则/政策类问题时，先调用 searchKnowledge 工具检索知识库，只依据检索结果回答；检索结果为空就答\"抱歉，知识库中未找到相关信息\"，严禁编造\n" +
            "5. 下单后一句话提醒30分钟支付即可\n" +
            "今天的日期是 " + java.time.LocalDate.now();

    private final ChatLanguageModel chatLanguageModel;
    private final TrainBookingTools trainBookingTools;
    private final RagTools ragTools;

    /** 每个会话一个 Assistant 实例（含独立对话记忆），sessionId 作为 key */
    private final Map<String, Assistant> assistants = new ConcurrentHashMap<>();

    public LangChain4jAssistantService(ChatLanguageModel chatLanguageModel,
                                       TrainBookingTools trainBookingTools,
                                       RagTools ragTools) {
        this.chatLanguageModel = chatLanguageModel;
        this.trainBookingTools = trainBookingTools;
        this.ragTools = ragTools;
    }

    /**
     * 对话入口：拿到（或新建）该会话的 Assistant，把用户消息交给它。
     */
    public String chat(String sessionId, String userMessage) {
        Assistant assistant = assistants.computeIfAbsent(sessionId, this::buildAssistant);
        return assistant.chat(userMessage);
    }

    /**
     * 为一个会话构建 Assistant：绑定对话模型、工具、记忆、系统提示词。
     *
     * tools(trainBookingTools, ragTools)：把两个类里所有标了 @Tool 的方法注册成工具，
     * LLM 需要时就会调用它们（这就是 Function Calling）。
     */
    private Assistant buildAssistant(String sessionId) {
        return AiServices.builder(Assistant.class)
                .chatLanguageModel(chatLanguageModel)
                .tools(trainBookingTools, ragTools)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))   // 最多保留 20 条历史，防超长
                .systemMessageProvider(memoryId -> SYSTEM_PROMPT)
                .build();
    }

    /**
     * 清空某会话的对话记忆（前端"清空对话"按钮调用）。
     */
    public void clearSession(String sessionId) {
        assistants.remove(sessionId);
    }
}
