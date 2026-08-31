package com.next.mq;

/**
 * 消息队列配置常量（Queue = 队列，Constants = 常量集合）
 *
 * RabbitMQ 的三个核心概念（类比快递系统）：
 *
 *   Exchange（交换机）→ 快递分拣中心——消息先到这里，看 routing key 决定往哪派
 *   Queue（队列）    → 快递柜/排队通道——消息在此排队等消费者取走
 *   Routing Key（路由键）→ 快递单号——Exchange 用它匹配要投递到哪个 Queue
 *
 *   流程：Producer 发消息 → Exchange（按 routing key 匹配） → Queue → Consumer 取走处理
 *
 * 为什么分两套（COMMON 和 DELAY）？
 *
 *   COMMON_*（普通队列）→ 即时处理：如扣库存、发短信，消息一到就消费
 *   DELAY_*（延迟队列） → 延时处理：如"30分钟后检查支付状态"，消息先挂起，到时间再消费
 *
 *   延迟队列原理（靠 rabbitmq_delayed_message_exchange 延迟交换机插件实现）：
 *     消息发到 DELAY_EXCHANGE（setDelayed(true) 标记为延迟模式）时带上 x-delay 头
 *     → 插件按 x-delay 毫秒数挂起消息，到期后按 routing key 投递到 DELAY_QUEUE → 消费者处理
 *     （DELAY = 延迟，x-delay = 消息头上的延迟时间属性，单位毫秒）
 */
public class QueueConstants {

    // ==================== 普通队列（即时消费） ====================

    /** 普通交换机名称（COMMON = 通用/普通，EXCHANGE = 交换机） */
    public static final String COMMON_EXCHANGE = "common_exchange";

    /** 普通队列名称（QUEUE = 队列），如扣库存、发短信等即时任务在这里排队 */
    public static final String COMMON_QUEUE = "common_queue";

    /** 普通路由键（ROUTING = 路由），Exchange 靠它匹配投递目标 */
    public static final String COMMON_ROUTING = "common_routing";

    // ==================== 延迟队列（延时消费） ====================

    /** 延迟交换机名称（DELAY = 延迟），setDelayed(true) 标记为延迟模式，处理延时消息的交换机 */
    public static final String DELAY_EXCHANGE = "user_exchange";

    /** 延迟队列名称，延迟交换机插件到期后把消息投递到这里等待消费 */
    public static final String DELAY_QUEUE = "user_queue";

    /** 延迟路由键，延迟交换机插件到期后用它把消息投进延迟队列 */
    public static final String DELAY_ROUTING = "user_routing";

}
