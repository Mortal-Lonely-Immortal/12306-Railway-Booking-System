package com.next.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DeepSeekFunctionCallingService {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekFunctionCallingService.class);
    private static final int MAX_TOOL_CALL_ROUNDS = 5;

    @Value("${spring.ai.openai.api-key}")
    private String apiKey;

    @Value("${spring.ai.openai.base-url}")
    private String baseUrl;

    @Value("${spring.ai.openai.chat.options.model}")
    private String model;

    @Autowired
    private TrainBookingTools trainBookingTools;

    private final RestTemplate restTemplate;

    {
        restTemplate = new RestTemplate();
        restTemplate.getMessageConverters().add(0,
            new StringHttpMessageConverter(StandardCharsets.UTF_8));
    }
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, List<Map<String, Object>>> sessions = new ConcurrentHashMap<>();

    // ==================== 工具定义（JSON Schema，供 LLM 选择调用） ====================

    private List<Map<String, Object>> getToolDefinitions() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // searchTrains
        Map<String, Object> searchTrains = new LinkedHashMap<>();
        searchTrains.put("type", "function");
        Map<String, Object> sf = new LinkedHashMap<>();
        sf.put("name", "searchTrains");
        sf.put("description", "根据出发站名、到达站名和出发日期搜索车次余票");
        sf.put("parameters", Map.of(
            "type", "object",
            "properties", Map.of(
                "fromStation", Map.of("type", "string", "description", "出发站名，如 北京、上海、三亚"),
                "toStation", Map.of("type", "string", "description", "到达站名，如 上海、杭州、东方"),
                "date", Map.of("type", "string", "description", "出发日期，格式 yyyy-MM-dd，如 2026-06-18")
            ),
            "required", List.of("fromStation", "toStation", "date")
        ));
        searchTrains.put("function", sf);
        tools.add(searchTrains);

        // bookTicket
        Map<String, Object> bookTicket = new LinkedHashMap<>();
        bookTicket.put("type", "function");
        Map<String, Object> bf = new LinkedHashMap<>();
        bf.put("name", "bookTicket");
        bf.put("description", "为用户下单订票。需要出发站名、到达站名、出发日期和车次编号");
        bf.put("parameters", Map.of(
            "type", "object",
            "properties", Map.of(
                "fromStation", Map.of("type", "string", "description", "出发站名，如 北京、上海、三亚"),
                "toStation", Map.of("type", "string", "description", "到达站名，如 上海、杭州、东方"),
                "date", Map.of("type", "string", "description", "出发日期，格式 yyyy-MM-dd，如 2026-06-18"),
                "trainNumber", Map.of("type", "string", "description", "车次编号，如 G1、D311、K1805")
            ),
            "required", List.of("fromStation", "toStation", "date", "trainNumber")
        ));
        bookTicket.put("function", bf);
        tools.add(bookTicket);

        // listTravellers
        Map<String, Object> listTravellers = new LinkedHashMap<>();
        listTravellers.put("type", "function");
        Map<String, Object> ltf = new LinkedHashMap<>();
        ltf.put("name", "listTravellers");
        ltf.put("description", "查询当前用户已添加的乘车人列表");
        ltf.put("parameters", Map.of("type", "object", "properties", Map.of()));
        listTravellers.put("function", ltf);
        tools.add(listTravellers);

        // cancelTicket
        Map<String, Object> cancelTicket = new LinkedHashMap<>();
        cancelTicket.put("type", "function");
        Map<String, Object> cf = new LinkedHashMap<>();
        cf.put("name", "cancelTicket");
        cf.put("description", "取消已购买的车票订单");
        cf.put("parameters", Map.of(
            "type", "object",
            "properties", Map.of(
                "orderId", Map.of("type", "string", "description", "订单号")
            ),
            "required", List.of("orderId")
        ));
        cancelTicket.put("function", cf);
        tools.add(cancelTicket);

        // queryOrders
        Map<String, Object> queryOrders = new LinkedHashMap<>();
        queryOrders.put("type", "function");
        Map<String, Object> qf = new LinkedHashMap<>();
        qf.put("name", "queryOrders");
        qf.put("description", "查询用户已有的订单列表");
        qf.put("parameters", Map.of("type", "object", "properties", Map.of()));
        queryOrders.put("function", qf);
        tools.add(queryOrders);

        return tools;
    }

    // ==================== 工具调用执行 ====================

    @SuppressWarnings("unchecked")
    private String executeTool(String functionName, String argumentsJson) {
        try {
            Map<String, Object> args = objectMapper.readValue(argumentsJson,
                new TypeReference<Map<String, Object>>() {});
            switch (functionName) {
                case "searchTrains":
                    return trainBookingTools.searchTrains(
                        (String) args.get("fromStation"),
                        (String) args.get("toStation"),
                        (String) args.get("date"));
                case "bookTicket":
                    return trainBookingTools.bookTicket(
                        (String) args.get("fromStation"),
                        (String) args.get("toStation"),
                        (String) args.get("date"),
                        (String) args.get("trainNumber"));
                case "listTravellers":
                    return trainBookingTools.listTravellers();
                case "cancelTicket":
                    return trainBookingTools.cancelTicket(
                        (String) args.get("orderId"));
                case "queryOrders":
                    return trainBookingTools.queryOrders();
                default:
                    return "未知工具：" + functionName;
            }
        } catch (Exception e) {
            log.error("工具调用失败: {} args={}", functionName, argumentsJson, e);
            return "工具调用出错：" + e.getMessage();
        }
    }

    // ==================== 核心聊天方法 ====================

    private static final String SYSTEM_PROMPT =
        "您是\"中国铁路12306\"官方智能助手。\n" +
        "职责：帮用户查询车次、查看余票、下单订票、查看乘车人、查询订单、取消订单。\n" +
        "可用工具：searchTrains(查余票)、bookTicket(下单订票)、listTravellers(查看乘车人)、queryOrders(查订单)、cancelTicket(取消订单)\n" +
        "规则：\n" +
        "1. 用户要求订票时直接调用 bookTicket，不要问是否登录——系统会自动处理登录检查\n" +
        "2. 订票需要出发站/到达站/日期/车次，信息不全时主动追问\n" +
        "3. 取消订单前先调用 queryOrders 确认订单，再用 cancelTicket\n" +
        "4. 中文回复，简洁友好\n" +
        "5. 下单后提醒用户30分钟内支付\n" +
        "今天的日期是 " + java.time.LocalDate.now();

    public String chat(String sessionId, String userMessage) {
        List<Map<String, Object>> messages = sessions.computeIfAbsent(sessionId,
            k -> {
                List<Map<String, Object>> msgs = new ArrayList<>();
                Map<String, Object> sysMsg = new LinkedHashMap<>();
                sysMsg.put("role", "system");
                sysMsg.put("content", SYSTEM_PROMPT);
                msgs.add(sysMsg);
                return msgs;
            });

        // 添加用户消息（对 messages 加锁防止并发请求破坏 tool/tool_calls 配对）
        Map<String, Object> userMsg = new LinkedHashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        synchronized (messages) {
            messages.add(userMsg);

            // 记录本轮开始位置，用于异常回滚
            int checkpoint = messages.size();

            try {
            // Function Calling 循环
            for (int round = 0; round < MAX_TOOL_CALL_ROUNDS; round++) {
                Map<String, Object> response = callDeepSeek(messages);
                log.info("DeepSeek response round {}: finish_reason={}, tool_calls={}",
                    round,
                    getFirstChoice(response).get("finish_reason"),
                    ((Map<String, Object>) getFirstChoice(response).get("message")).containsKey("tool_calls"));

                Map<String, Object> choice = getFirstChoice(response);
                Map<String, Object> assistantMsg = (Map<String, Object>) choice.get("message");
                if (assistantMsg == null) continue;

                List<Map<String, Object>> toolCalls =
                    (List<Map<String, Object>>) assistantMsg.get("tool_calls");

                if (toolCalls != null && !toolCalls.isEmpty()) {
                    messages.add(assistantMsg);

                    for (Map<String, Object> tc : toolCalls) {
                        String fnName = (String) ((Map<String, Object>) tc.get("function")).get("name");
                        String fnArgs = (String) ((Map<String, Object>) tc.get("function")).get("arguments");
                        log.info("Tool call: {} args={}", fnName, fnArgs);
                        String toolResult = executeTool(fnName, fnArgs);
                        log.info("Tool result for {}: {}", fnName,
                            toolResult != null ? toolResult.substring(0, Math.min(200, toolResult.length())) : "null");

                        Map<String, Object> toolMsg = new LinkedHashMap<>();
                        toolMsg.put("role", "tool");
                        toolMsg.put("tool_call_id", tc.get("id"));
                        toolMsg.put("content", toolResult);
                        messages.add(toolMsg);
                    }
                } else {
                    messages.add(assistantMsg);
                    String content = (String) assistantMsg.get("content");
                    // 限制历史长度，但不能破坏 tool/tool_calls 配对
                    trimHistory(sessionId, messages);
                    return content != null ? content : "";
                }
            }

            return "抱歉，处理您的请求时遇到了问题，请稍后再试。";
            } catch (Exception e) {
                // 异常时回滚本轮新增的消息，防止 tool 孤儿
                while (messages.size() > checkpoint) {
                    messages.remove(messages.size() - 1);
                }
                throw e;
            }
        } // synchronized
    }

    /**
     * 截断历史消息，保证不会切断 assistant(tool_calls) 和 tool 的配对。
     */
    private void trimHistory(String sessionId, List<Map<String, Object>> messages) {
        if (messages.size() <= 20) return;
        // 从末尾向前找安全截断点：确保 tool 消息前面有对应的 assistant+tool_calls
        int keep = 10;
        int start = messages.size() - keep;
        // 如果截断后第一条是 tool，向前扩展到它的配对 assistant+tool_calls
        while (start > 1 && "tool".equals(messages.get(start).get("role"))) {
            start--;
        }
        // 确保第一条是 system
        if (start <= 1) start = 1;
        List<Map<String, Object>> trimmed = new ArrayList<>(
            messages.subList(start, messages.size()));
        // 补充 system prompt
        if (!"system".equals(trimmed.get(0).get("role"))) {
            Map<String, Object> sysMsg = new LinkedHashMap<>();
            sysMsg.put("role", "system");
            sysMsg.put("content", SYSTEM_PROMPT);
            trimmed.add(0, sysMsg);
        }
        sessions.put(sessionId, trimmed);
    }

    public void clearSession(String sessionId) {
        sessions.remove(sessionId);
    }

    // ==================== HTTP 调用 DeepSeek API ====================

    @SuppressWarnings("unchecked")
    private Map<String, Object> callDeepSeek(List<Map<String, Object>> messages) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("tools", getToolDefinitions());
        body.put("temperature", 0.1);

        log.info("DeepSeek request: model={}, msgCount={}, toolCount={}",
            model, messages.size(), ((List<?>) body.get("tools")).size());

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<byte[]> response = restTemplate.exchange(
                baseUrl + "/v1/chat/completions",
                HttpMethod.POST, request, byte[].class);
            String responseBody = new String(response.getBody(), StandardCharsets.UTF_8);
            return objectMapper.readValue(responseBody,
                new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("DeepSeek API 调用失败", e);
            throw new RuntimeException("AI 服务暂时不可用：" + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getFirstChoice(Map<String, Object> response) {
        List<Map<String, Object>> choices =
            (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new RuntimeException("DeepSeek 返回空响应");
        }
        return choices.get(0);
    }
}
