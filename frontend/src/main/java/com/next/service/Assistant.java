package com.next.service;

/**
 * AI 助手的接口（AiServices 会基于这个接口动态生成代理实现）
 *
 * 这是 LangChain4j 的 AiServices 用法：你只定义一个"想要的能力"的接口，
 * LangChain4j 会在运行时生成一个实现类，自动处理：把参数当用户消息发出去、
 * 触发 Function Calling 调用 @Tool 方法、把最终结果当返回值还回来。
 *
 * 方法签名约定：入参是用户消息，返回值是助手回复文本。
 */
public interface Assistant {

    String chat(String userMessage);
}
