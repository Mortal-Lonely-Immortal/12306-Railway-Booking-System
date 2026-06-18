package com.next.mq;

/**
 * 消息队列主题常量（Queue = 队列，Topic = 主题/话题）
 *
 * 干什么的？
 *   消息队列（MQ = Message Queue）就像一个异步任务中转站——一个模块发消息到某个 Topic，
 *   另一个模块监听同一个 Topic 收到消息后处理。发的人和收的人不用互相等，各干各的。
 *
 * 为什么要用 MQ？
 *   比如下单后要扣座位、发短信、记日志——这些不需要让用户等，扔进 MQ 异步处理即可。
 *   下单接口快速返回，后续任务后台慢慢消化。
 *
 * 这个类定义所有 Topic 的编号（类似 ErrorCode 定义错误码），
 * 发消息时指定 Topic，消费端按 Topic 号分类处理。
 *
 * 类比：Topic 就像收音机的频道——你调到哪个频道就听到哪个台，
 *   发消息的人往频道1广播，所有监听频道1的人都能收到。
 */
public class QueueTopic {

    /** 测试用（TEST = 测试），开发调试时随便发，不改线上数据 */
    public static final int TEST = 0;

    /** 座位占位回滚（SEAT = 座位，PLACE = 占位，ROLLBACK = 回滚）
     *  用户下单占座后超时未支付 → 发这个消息 → 把占的座位释放回去 */
    public static final int SEAT_PLACE_ROLLBACK = 1;

    /** 订单创建（ORDER = 订单，CREATE = 创建）
     *  用户提交订单 → 发这个消息 → 后续扣库存、生成车票 */
    public static final int ORDER_CREATE = 2;

    /** 订单支付延迟检查（DELAY = 延迟，CHECK = 检查）
     *  订单创建后开始计时 → 30分钟到了 → 检查用户付没付 → 没付就取消 */
    public static final int ORDER_PAY_DELAY_CHECK = 3;

    /** 订单取消（CANCEL = 取消）
     *  超时未支付或用户主动取消 → 发这个消息 → 释放座位、退款 */
    public static final int ORDER_CANCEL = 4;

    /** 订单支付成功（PAY = 支付，SUCCESS = 成功）
     *  用户付款完成 → 发这个消息 → 出票、发短信通知 */
    public static final int ORDER_PAY_SUCCESS = 5;

}
