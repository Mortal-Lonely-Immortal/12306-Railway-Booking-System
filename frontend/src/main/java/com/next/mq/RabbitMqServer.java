package com.next.mq;
// Lists（列表工具）：Guava 的 List 工具，Lists.newArrayList(a) = new ArrayList<>(Arrays.asList(a))
import com.google.common.collect.Lists;
// TrainOrder（订单模型）：common 模块的实体，存订单号、用户id、金额等
import com.next.model.TrainOrder;
// TrainOrderDetail（订单详情模型）：一笔订单的具体购票明细（订单→多张票）
import com.next.model.TrainOrderDetail;
// TrainOrderDetailMapper（订单详情 DAO）：操作 train_order_detail 表的 MyBatis Mapper
import com.next.orderDao.TrainOrderDetailMapper;
// TrainSeatMapper（座位 DAO）：操作 train_seat 表的 MyBatis Mapper
import com.next.seatDao.TrainSeatMapper;
// JsonMapper（JSON 映射工具）：对象 ↔ JSON 互转，反序列化 MQ 消息体用
import com.next.util.JsonMapper;
// @Slf4j（日志注解）：Lombok，注入 log 对象
import lombok.extern.slf4j.Slf4j;
// TypeReference（类型引用）：
//   【报错原因】原来 import org.codehaus.jackson.type.TypeReference（Jackson 1.x），
//   但 frontend 模块的 JsonMapper 已经迁移到 Jackson 2.x（com.fasterxml.jackson）。
//   两个版本的 TypeReference 不兼容——Jackson 1.x 的 TypeReference 不能传给 Jackson 2.x 的 readValue()。
//   必须和 JsonMapper 用的 Jackson 版本保持一致，否则编译报 "不兼容的类型"。
import com.fasterxml.jackson.core.type.TypeReference;
// @RabbitListener（RabbitMQ 监听器）：标记方法为消息消费者，queues 属性指定监听哪个队列
import org.springframework.amqp.rabbit.annotation.RabbitListener;
// @Component（组件注解）：注册为 Spring Bean，Spring 启动时扫描并实例化
import org.springframework.stereotype.Component;
// @Resource（资源注入）：按名称注入 Bean
import javax.annotation.Resource;
import java.util.List;

/**
 * RabbitMQ 消息消费者（RabbitMq = RabbitMQ 消息中间件，Server = 服务/消费者）
 *
 * 干什么的？
 *   监听 RabbitMQ 的 common_queue 队列，有消息到达时自动调用 @RabbitListener 标记的方法，
 *   根据消息的 topic（类型编号）分发给对应的业务处理逻辑。
 *
 * 和 RabbitMqConfig 的关系：
 *   RabbitMqConfig  → 建房（建 Exchange、Queue、Binding）
 *   RabbitMqServer  → 住人（监听队列、消费消息、处理业务）
 *
 * @RabbitListener 原理：
 *   Spring 会自动创建一条长连接到 RabbitMQ，告诉服务器"这个队列有消息就通知我"。
 *   有消息到达时，Spring 自动调用这个 receive 方法，把消息内容作为参数传进来。
 */
@Component          // Spring 扫描 → 实例化 → 注册消费者连接
@Slf4j              // 注入 log，消费异常时记录日志
public class RabbitMqServer {

    @Resource
    private TrainOrderDetailMapper trainOrderDetailMapper;

    @Resource
    private TrainSeatMapper trainSeatMapper;

    /**
     * 接收普通队列消息（Receive = 接收，Listener = 监听器）
     *
     * @RabbitListener(queues = QueueConstants.COMMON_QUEUE)：
     *   监听 "common_queue" 队列，有消息到达时 Spring 自动调这个方法，
     *   message 参数就是 MessageBody JSON 字符串（RabbitMQ 消息体默认是 byte[] 转 String）
     *
     * @param message  消息 JSON 字符串，如 {"topic":2,"delay":0,"sendTime":...,"detail":"{...}"}
     */
    @RabbitListener(queues = QueueConstants.COMMON_QUEUE)
    public void receive(String message) {
        log.info("common queue receive message: {}", message);

        try {
            // ① 反序列化——把 JSON 字符串还原成 MessageBody 对象
            MessageBody messageBody = JsonMapper.string2Obj(message, new TypeReference<MessageBody>() {});

            // ② topic 判空
            // MessageBody.topic 定义为 Integer（包装类），默认值是 null 而不是 0。
            // null = 发送方忘了设 topic → 跳过不处理；非 null = 真的设了值 → 往下走。
            // switch 遇到 null 会自动拆箱（Integer → int）时抛 NullPointerException，
            // 所以 null 必须在进 switch 之前拦掉。
            if (messageBody.getTopic() == null) {
                log.warn("message topic is null, skip. message: {}", message);
                return;
            }

            // ③ 按 topic 分发——用 switch 匹配消息类型，每种 topic 走各自的业务逻辑
            // 这里 switch 的参数是 Integer，Java 5+ 自动拆箱成 int 匹配 case
            switch (messageBody.getTopic()) {

                case QueueTopic.ORDER_CREATE:
                    log.info("order create message:{}", message);
                    // TODO: 订单创建——扣库存、生成 ticket 记录
                    break;

                case QueueTopic.ORDER_CANCEL:
                    log.info("order cancel message:{}", message);
                    // 反序列化 detail 字段——detail 里装的是订单信息 JSON
                    TrainOrder trainOrder = JsonMapper.string2Obj(
                            messageBody.getDetail(), new TypeReference<TrainOrder>() {});

                    // ④ 查订单详情列表——一笔订单可能买了多张票（如同时买北京→上海 + 上海→杭州）
                    // 【报错原因】原来写 trainOrder.getOderId()——Oder 少了字母 r，是 Order。
                    List<TrainOrderDetail> trainOrderDetailList = trainOrderDetailMapper
                            .getByParentOrderIdList(Lists.newArrayList(trainOrder.getOrderId()));

                    // 遍历订单下的每张票，逐一调 cancelSeat 释放座位
                    for (TrainOrderDetail trainOrderDetail : trainOrderDetailList) {
                        // cancelSeat：把座位状态置为 0（空闲）、清空 user_id/traveller_id/ticket
                        trainSeatMapper.cancelSeat(
                                trainOrderDetail.getTrainNumberId(),
                                trainOrderDetail.getTicket(),
                                trainOrderDetail.getCarriageNumber(),
                                trainOrderDetail.getRowNumber(),
                                trainOrderDetail.getSeatNumber(),
                                trainOrderDetail.getUserId(),
                                trainOrderDetail.getTravellerId());
                    }
                    log.info("order cancel seat success, message:{}", message);
                    break;

                case QueueTopic.ORDER_PAY_SUCCESS:
                    log.info("order pay success, message:{}", message);
                    // TODO: 支付成功——出票、发短信通知
                    break;

                case QueueTopic.SEAT_PLACE_ROLLBACK:
                    log.info("seat place rollback, message:{}", message);
                    // TODO: 座位占位回滚——超时未支付释放占用的座位
                    break;

                case QueueTopic.ORDER_PAY_DELAY_CHECK:
                    log.info("order pay delay check, message:{}", message);
                    // TODO: 延迟检查——30分钟后查支付状态，未付则取消
                    break;

                default:
                    // 未知 topic——可能 QueueTopic 加了新常量但这里没收，记录日志方便追踪
                    log.warn("unknown topic: {}, no handler, message:{}", messageBody.getTopic(), message);
            }
        } catch (Exception e) {
            log.error("common queue message handle exception, msg:{}", message, e);
        }
    }
}
   

    

