package com.next.controller;

import com.next.common.JsonData;
import com.next.common.RequestHolder;
import com.next.model.TrainUser;
import com.next.service.DeepSeekFunctionCallingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/ai")
public class AiChatController {

    @Autowired
    private DeepSeekFunctionCallingService aiService;

    /**
     * 聊天接口（同步返回，含 Function Calling）
     * POST /ai/chat  body: {"message": "帮我查票", "sessionId": "xxx"}
     */
    @PostMapping("/chat")
    public JsonData chat(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        String userMessage = request.get("message");
        if (userMessage == null || userMessage.isBlank()) {
            return JsonData.fail("消息不能为空");
        }
        String sessionId = request.getOrDefault("sessionId", UUID.randomUUID().toString());

        // 从 HTTP Session 读取当前用户并设入 ThreadLocal，供 Tool 方法调用
        TrainUser sessionUser = (TrainUser) httpRequest.getSession().getAttribute("user");
        if (sessionUser != null) {
            RequestHolder.add(sessionUser);
        }
        try {
            String reply = aiService.chat(sessionId, userMessage);
            Map<String, String> data = Map.of("reply", reply, "sessionId", sessionId);
            return JsonData.success(data);
        } finally {
            if (sessionUser != null) {
                RequestHolder.remove();
            }
        }
    }

    /**
     * 清除对话历史
     * POST /ai/chat/clear  body: {"sessionId": "xxx"}
     */
    @PostMapping("/chat/clear")
    public JsonData clearChat(@RequestBody Map<String, String> request) {
        String sessionId = request.get("sessionId");
        if (sessionId != null) {
            aiService.clearSession(sessionId);
        }
        return JsonData.success();
    }
}
