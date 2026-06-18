package com.next.mq;

// @Getter / @Setter（取值器 / 设值器）：Lombok 注解，自动生成所有字段的 getXxx() / setXxx()
// @ToString（转字符串）：Lombok 注解，自动生成 toString() 方法，打印 MessageBody(topic=3, delay=1800000, ...) 格式
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 消息体（Message = 消息，Body = 身体/内容）
 *
 * 干什么的？
 *   MQ 消息的通用封装——所有业务消息都用这一个类承载，topic 字段区分消息类型，
 *   detail 字段装具体的业务数据（通常是 JSON 字符串），接收端根据 topic 决定怎么解析 detail。
 *
 * 为什么需要一个通用的 MessageBody？
 *   不用每个业务各写一个消息类（OrderCreateMessage、PaySuccessMessage...），
 *   一个类 + 一个 topic 区分类型 + 一个 detail 装 JSON = 所有消息都能发。
 *   类似于快递单——发件地址收件地址不同，但面单格式统一。
 *
 * 四个字段：
 *   topic    → 消息类型（对应 QueueTopic 的 1~5），接收端靠它分辨"这是什么消息"
 *   delay    → 延时毫秒数，0 = 即时消费，>0 = 延迟队列（如 1800000ms = 30分钟）
 *   sendTime → 发送时间戳，发消息时自动打上（System.currentTimeMillis() = 1970年至今的毫秒数）
 *   detail   → 业务数据 JSON，如 {"orderId":123,"userId":456}，具体格式由每种消息自己约定
 */
@Getter
@Setter
@ToString
public class MessageBody {

    /**
     * 消息主题（topic = 主题/类型编号），对应 QueueTopic 里定义的常量：
     *   0=TEST  1=SEAT_PLACE_ROLLBACK  2=ORDER_CREATE
     *   3=ORDER_PAY_DELAY_CHECK  4=ORDER_CANCEL  5=ORDER_PAY_SUCCESS
     *
     * 为什么用 Integer（包装类）而不是 int（基本类型）？
     *   Integer 默认值是 null，可以区分"没设置主题"和"主题=0（TEST测试消息）"两种情况。
     *   如果用 int，默认值是 0，跟 QueueTopic.TEST 撞值，没法判断 topic 是不是被人设过。
     *   用 Integer 后，判 null = 没设置直接跳过，不为 null = 真的发了消息才处理。
     *
     * 接收端靠这个值判断：拿到消息后按哪种方式处理
     */
    private Integer topic;

    /**
     * 延迟毫秒数（delay = 延迟，单位：毫秒 ms）
     *
     * 0 = 即时消费（走 COMMON_* 交换机和队列），发出去马上被消费者取走
     * >0 = 延迟消费（走 DELAY_* 交换机和队列），如支付倒计时 1800000ms = 30分钟
     *
     * 实际案例：用户下单后发 delay=1800000 的消息 → 30分钟后自动检查支付状态
     */
    private int delay; // 毫秒

    /**
     * 发送时间戳（send = 发送，Time = 时间）
     *
     * System.currentTimeMillis() = 从 1970-01-01 00:00:00 UTC 到现在的毫秒数（也叫 Unix 时间戳）
     * new MessageBody() 时就自动打上当前时间，接收端可用来计算消息在队列里排队了多久
     */
    private long sendTime = System.currentTimeMillis();

    /**
     * 业务数据详情（detail = 详情/明细），JSON 格式字符串
     *
     * 为什么用 String 而不是一个具体的对象？
     *   不同 topic 要装的数据不同——扣座位的消息装座位号，出票的消息装订单号。
     *   用 String（JSON）就不用给每种消息定义单独的类，接收端根据 topic 选择对应的 TypeReference 解析即可。
     *
     * 例：
     *   topic=ORDER_CREATE → detail = {"orderId":123, "userId":456, "seatIds":[7,8]}
     *   topic=ORDER_CANCEL → detail = {"orderId":123, "cancelReason":"用户主动取消"}
     */
    private String detail;
}
