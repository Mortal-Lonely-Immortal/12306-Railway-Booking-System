# 12306 智能订票助手 —— Spring AI 集成方案

## 一、整体架构

```
用户在前端聊天窗口说话 "帮我订一张 5月25号 北京到上海的高铁一等座"
        ↓
Vue/React 前端 → HTTP POST /chat → Spring Boot 后端
        ↓
ChatClient（AI 大脑）自动决策：
  ① 理解用户意图：搜车次
  ② 调 searchTrains("北京", "上海", "2025-05-25")
  ③ 拿到结果 → 展示给用户选择
  ④ 用户说"第一趟" → 调 querySeats("G101")
  ⑤ 用户说"买" → 调 bookTicket("G101", "1F")
  ⑥ 返回结果："已为您订好G101一等座1F，祝旅途愉快！"
```

## 二、核心概念

| 概念 | 大白话 | 在本项目里是啥 |
|------|--------|---------------|
| **Function Calling（工具调用）** | AI 自己决定"我要调哪个方法" | searchTrains（查车次）、querySeats（查座位）、bookTicket（下单） |
| **RAG（检索增强生成）** | AI 回答前先去知识库翻资料 | 退改签政策、票价规则、学生票规定等说明文档 |
| **ChatMemory（对话记忆）** | 记住用户前面说过的话 | "我叫张三" → 后面所有对话都记得这个名字 |
| **System Prompt（系统提示词）** | 给 AI 一个人设和规则 | "你是 12306 订票助手，帮用户查票选票下单" |
| **LLM（大语言模型）** | AI 的底层大脑 | 通义千问（阿里云 DashScope），国内好用且免费额度够用 |

## 三、技术选型

| 层 | 选择 | 原因 |
|----|------|------|
| AI 框架 | Spring AI 1.0+ | Spring 生态原生集成，和项目架构一致 |
| 大模型 | 通义千问（阿里云 DashScope） | 国内最好用，中文理解准确，免费额度 100 万 Token |
| 向量数据库（RAG） | PGVector 或 SimpleVectorStore | PostgreSQL 自带，不需要多装一个中间件 |
| 对话记忆 | InMemoryChatMemory（开发）/ Redis（生产） | 单机用内存，多机用 Redis |
| 前端 | 本项目已有的 Vue/React | 加一个聊天组件即可 |

## 四、依赖添加

### 4.1 根 pom.xml `<dependencyManagement>` 中加版本号

```xml
<spring-ai.version>1.0.0-M4</spring-ai.version>
```

### 4.2 backend/pom.xml 加依赖

```xml
<!-- Spring AI 核心 -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-spring-boot-autoconfigure</artifactId>
    <version>${spring-ai.version}</version>
</dependency>

<!-- 通义千问大模型接入 -->
<dependency>
    <groupId>com.alibaba.cloud.ai</groupId>
    <artifactId>spring-ai-alibaba-starter</artifactId>
    <version>1.0.0-M3.3</version>
</dependency>
```

### 4.3 application.properties 加配置

```properties
# 通义千问 API Key（去阿里云 DashScope 官网申请）
spring.ai.dashscope.api-key=你的API_KEY
# 模型名
spring.ai.dashscope.chat.options.model=qwen-plus
# 温度参数（0-1，越低回答越确定，越高越有创意，订票场景建议 0.1）
spring.ai.dashscope.chat.options.temperature=0.1
```

## 五、需要新建的文件

### 5.1 `exception/AiException.java` —— AI 异常类

```java
package com.next.exception;

public class AiException extends BusinessException {
    public AiException(String message) {
        super(message);
    }
}
```

### 5.2 `service/TrainBookingTools.java` —— 暴露给 AI 的工具方法

```java
package com.next.service;

import com.next.beans.PageQuery;
import com.next.beans.PageResult;
import com.next.common.TrainSeatLevel;
import com.next.model.TrainNumber;
import com.next.model.TrainSeat;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订票工具类 —— AI 能调的所有方法都定义在这里
 *
 * @Tool         标记一个方法可以让 AI 调用
 * @ToolParam    标记方法的参数，给 AI 描述这个参数是干什么的
 * description   AI 决定调哪个方法时，全靠这个描述文字来判断
 */
@Service
public class TrainBookingTools {

    // ==================== 已有 Service 注入 ====================

    @Autowired
    private TrainNumberService trainNumberService;   // 你已有的车次查询 Service
    @Autowired
    private TrainSeatService trainSeatService;       // 你已有的座位查询 Service
    @Autowired
    private OrderService orderService;               // 你已有的下单 Service

    // ==================== 工具方法 ====================

    /**
     * 搜索车次
     * AI 理解到用户想查"北京到上海的票"时，会自动调这个方法
     */
    @Tool(description = "根据出发地、目的地和出发日期搜索可用的火车车次列表")
    public List<TrainNumber> searchTrains(
        @ToolParam(description = "出发地，如 北京、上海、广州") String fromStation,
        @ToolParam(description = "目的地，如 上海、杭州、深圳") String toStation,
        @ToolParam(description = "出发日期，格式 yyyy-MM-dd，如 2025-05-25") String date) {

        return trainNumberService.search(fromStation, toStation, date);
    }

    /**
     * 查询座位剩余情况
     * 用户选定某趟车后，AI 调这个看还有哪些座位可选
     */
    @Tool(description = "查询指定车次的剩余座位情况，返回各等级的余票数量")
    public List<TrainSeat> querySeats(
        @ToolParam(description = "车次号，如 G101、D311") String trainNumberId) {

        return trainSeatService.queryAvailableSeats(trainNumberId);
    }

    /**
     * 下单订票
     * 用户确认后，AI 调这个完成下单
     */
    @Tool(description = "为用户下单订票，创建一笔车票订单")
    public String bookTicket(
        @ToolParam(description = "车次号，如 G101") String trainNumberId,
        @ToolParam(description = "出发日期，格式 yyyy-MM-dd") String date,
        @ToolParam(description = "座位等级，0=特等座 1=一等座 2=二等座") int seatLevel,
        @ToolParam(description = "购票人姓名") String passengerName) {

        return orderService.createOrder(trainNumberId, date, seatLevel, passengerName);
    }

    /**
     * 取消订单
     */
    @Tool(description = "根据订单号取消已购买的火车票")
    public String cancelTicket(
        @ToolParam(description = "订单号") String orderId) {

        return orderService.cancelOrder(orderId);
    }
}
```

### 5.3 `config/AiChatConfig.java` —— ChatClient 配置

```java
package com.next.config;

import com.next.service.TrainBookingTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 聊天客户端配置
 *
 * ChatClient = 聊天客户端，负责：
 *   1. 接收用户消息
 *   2. 带上系统提示词 + 历史对话 + 可用工具列表
 *   3. 发给大模型
 *   4. 大模型决定回话还是调工具 → 返回结果
 */
@Configuration
public class AiChatConfig {

    /**
     * 对话记忆（用内存存，重启丢失。生产环境换成 Redis 持久化）
     */
    @Bean
    public ChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    /**
     * ChatClient —— AI 的核心大脑
     *
     * defaultSystem()   系统提示词：告诉 AI "你是谁、什么能做什么不能做"
     * defaultAdvisors() 增强器：
     *   PromptChatMemoryAdvisor → 把历史对话拼进每次请求
     *   SimpleLoggerAdvisor     → 打日志，方便调试看 AI 在做啥
     * defaultTools()    把工具类里的 @Tool 方法名注册进去
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder,
                                  ChatMemory chatMemory,
                                  TrainBookingTools bookingTools) {
        return builder
            .defaultSystem("""
                您是"中国铁路 12306"官方智能助手。
                
                您的职责：
                1. 帮用户查询车次、查看余票、下单订票、取消订单
                2. 回答火车出行相关的问题
                
                规则：
                1. 订票前必须确认：出发地、目的地、日期、座位等级
                2. 取消订单前必须确认订单号
                3. 不要替用户做决定，提供选项让用户选
                4. 用户没说明白的，主动询问
                5. 用中文回复，语气友好礼貌
                
                今天的日期是 {current_date}
                """)
            .defaultAdvisors(
                new PromptChatMemoryAdvisor(chatMemory),
                new SimpleLoggerAdvisor())
            .defaultTools(
                "searchTrains",
                "querySeats",
                "bookTicket",
                "cancelTicket")
            .build();
    }
}
```

### 5.4 `controller/AiChatController.java` —— 对接前端聊天

```java
package com.next.controller;

import com.next.common.JsonData;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * AI 对话接口
 *
 * 前端聊天框 → POST /chat → ChatClient → 通义千问 → 流式返回回复
 */
@RestController
@RequestMapping("/ai")
public class AiChatController {

    @Autowired
    private ChatClient chatClient;

    /**
     * 聊天接口（流式返回，用户体验好——AI 边说边显示）
     *
     * 前端请求：POST /ai/chat
     *   body: {"message": "帮我查一下 5 月 25 号 北京到上海的高铁"}
     *
     * Flux<String> = 流式字符串 = 服务器推送一串文字流
     *   每个字一到就立刻推给前端，前端逐字显示，就像 ChatGPT 那样
     */
    @PostMapping("/chat")
    public Flux<String> chat(@RequestBody Map<String, String> request) {
        String userMessage = request.get("message");
        return chatClient.prompt()
            .user(userMessage)            // 用户说的话
            .stream()                     // 流式调用
            .content();                   // 只取文本内容
    }

    /**
     * 清除对话历史（重新开始一轮对话）
     */
    @PostMapping("/chat/clear")
    public JsonData clearChat(@RequestBody Map<String, String> request) {
        String conversationId = request.get("conversationId");
        // 后续实现……目前先返回成功
        return JsonData.success();
    }
}
```

### 5.5 `service/TicketKnowledgeService.java` —— 知识库（RAG，可选，后续做）

```java
package com.next.service;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 订票知识库服务（RAG = 检索增强生成）
 *
 * 把退改签政策、学生票规则等文档向量化存起来，
 * 用户问相关问题（如"怎么退票"）时，AI 先从知识库搜到相关政策，
 * 再结合政策内容回答，减少 AI 胡说八道
 */
@Service
public class TicketKnowledgeService {

    @Autowired
    private VectorStore vectorStore;    // 向量数据库（用于相似文本搜索）

    /**
     * 把政策文档灌进知识库（初始化时跑一次）
     * 比如：退票规则.txt、学生票规则.txt、行李规定.txt ...
     */
    public void loadKnowledgeBase() {
        // 读取 resources/knowledge/*.txt 文件
        // 调用 vectorStore.add() 存进去
        // 后续搜索时 AI 会自动调用
    }
}
```

## 六、文件清单

需要在 `backend/` 下新建：

```
backend/src/main/java/com/next/
├── exception/
│   └── AiException.java              ← 新建
├── service/
│   ├── TrainBookingTools.java        ← 新建
│   └── TicketKnowledgeService.java   ← 新建（RAG，后续做可先不建）
├── config/
│   └── AiChatConfig.java             ← 新建
└── controller/
    └── AiChatController.java         ← 新建

backend/src/main/resources/
├── application.properties            ← 加配置
└── knowledge/                         ← 新建文件夹（放政策文档）
    ├── 退票规则.txt
    ├── 改签规则.txt
    └── 学生票规则.txt
```

## 七、开发顺序建议

| 步骤 | 做什么 | 依赖 |
|------|--------|------|
| 1 | 加 pom.xml 依赖 + application.properties 配置 | 无 |
| 2 | 新建 `AiException.java` | 无 |
| 3 | 新建 `TrainBookingTools.java` | 需要已有的查车次、查座位、下单 Service 先写好 |
| 4 | 新建 `AiChatConfig.java` | 依赖步骤 3 |
| 5 | 新建 `AiChatController.java` | 依赖步骤 4 |
| 6 | 前端加聊天组件 | 依赖步骤 5 |
| 7 | 新建 `TicketKnowledgeService.java`（RAG 知识库） | 后续优化 |

## 八、注意事项

1. **Function Calling 参数不超过 5 个**：参数太多 AI 容易填错
2. **@Tool 描述一定要写清楚**：AI 全靠你写的 description 来判断"用户说的是不是要调这个"
3. **实际下单前一定要多次确认**：AI 可能理解错用户意图，工具方法里做好二次校验
4. **API Key 不要提交到 Git**：写在 `application.properties` 里记得加 `.gitignore`
5. **生产环境 ChatMemory 用 Redis 持久化**：开发环境用内存就够了，重启就丢
