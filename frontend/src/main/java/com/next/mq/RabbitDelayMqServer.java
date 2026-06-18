package com.next.mq;

// RollbackSeatDto（座位回滚 DTO）：延迟消息 detail 里装的数据，含要回滚的座位和起始站列表
//   TODO: 这个类还不存在，需要在 com.next.dto 包下创建
import com.next.dto.RollbackSeatDto;
// TrainOrder（订单模型）：延迟检查支付时取订单号
import com.next.model.TrainOrder;
// TrainOrderService（订单 Service）：提供 delayCheckOrder() 查支付状态、未付取消
//   TODO: 这个类还不存在，需要在 com.next.service 包下创建
import com.next.service.TrainOrderService;
// TrainSeatService（座位 Service）：提供 batchRollbackSeat() 批量释放座位
//   当前只在 backend 模块存在，frontend 模块需要自己的副本或跨模块依赖
import com.next.service.TrainSeatService;
// JsonMapper（JSON 映射工具）：反序列化 MQ 消息
import com.next.util.JsonMapper;
// @Slf4j（日志注解）：Lombok，注入 log
import lombok.extern.slf4j.Slf4j;
// TypeReference（类型引用）：Jackson 2.x 的泛型令牌
//   【报错原因】原来 import org.codehaus.jackson.type.TypeReference（Jackson 1.x），
//   但 frontend 模块的 JsonMapper 已经迁移到 Jackson 2.x（com.fasterxml.jackson），
//   版本不一致导致编译错误
import com.fasterxml.jackson.core.type.TypeReference;
// @RabbitListener（RabbitMQ 监听器）：监听 DELAY_QUEUE
import org.springframework.amqp.rabbit.annotation.RabbitListener;
// @Component（组件注解）：注册为 Spring Bean
import org.springframework.stereotype.Component;
// @Resource（资源注入）：注入 Service Bean
import javax.annotation.Resource;

/**
 * RabbitMQ 延迟队列消费者（Delay = 延迟，Server = 服务/消费者）
 *
 * 和 RabbitMqServer 的分工：
 *   RabbitMqServer       → 监听 COMMON_QUEUE（普通队列），处理即时消息
 *   RabbitDelayMqServer  → 监听 DELAY_QUEUE（延迟队列），处理延时到达的消息
 *
 * 延迟消息的完整链路：
 *   ① RabbitMqClient.sendDelay(msg, 1800000)  → 发到 DELAY_EXCHANGE，设 x-delay=1800000
 *   ② DELAY_EXCHANGE 挂起 30 分钟（rabbitmq_delayed_message_exchange 插件负责）
 *   ③ 30 分钟后插件把消息投进 DELAY_QUEUE
 *   ④ RabbitDelayMqServer 收到 → 按 topic 分发处理
 *
 * 当前处理两种延迟消息：
 *   SEAT_PLACE_ROLLBACK    → 座位占位超时 → 批量释放座位
 *   ORDER_PAY_DELAY_CHECK  → 支付超时检查 → 查支付状态，未付则取消订单
 */
@Component
@Slf4j
public class RabbitDelayMqServer {

    @Resource
    private TrainSeatService trainSeatService;

    @Resource
    private TrainOrderService trainOrderService;

    /**
     * 接收延迟队列消息
     *
     * @RabbitListener(queues = QueueConstants.DELAY_QUEUE)：
     *   监听 "user_queue"——延迟消息到达时 Spring 自动调这个方法
     *
     * @param message  消息 JSON 字符串，如 {"topic":1,"delay":1800000,"detail":"{...}"}
     */
    @RabbitListener(queues = QueueConstants.DELAY_QUEUE)
    public void receive(String message) {
        log.info("delay queue receive message, {}", message);

        try {
            // ① 反序列化——JSON → MessageBody
            MessageBody messageBody = JsonMapper.string2Obj(message, new TypeReference<MessageBody>() {});

            // ② 消息体为空 → 跳过
            if (messageBody == null) {
                return;
            }

            // ③ 按 topic 分发延迟消息
            switch (messageBody.getTopic()) {

                /**
                 * SEAT_PLACE_ROLLBACK（座位占位回滚）：
                 *   用户下单时占座，但超时未支付 → 发延迟消息 → 到期后释放座位
                 *
                 * detail JSON 反序列化为 RollbackSeatDto：
                 *   dto.getTrainSeat()       → 需要回滚的座位列表
                 *   dto.getFromStationIdList() → 起始站 ID 列表
                 *
                 * messageBody.getDelay() → 当初设置了多少延迟，便于记录/日志
                 */
                case QueueTopic.SEAT_PLACE_ROLLBACK:
                    RollbackSeatDto dto = JsonMapper.string2Obj(
                            messageBody.getDetail(), new TypeReference<RollbackSeatDto>() {});
                    trainSeatService.batchRollbackSeat(dto.getTrainSeat(),
                            dto.getFromStationIdList(), messageBody.getDelay());
                    break;

                /**
                 * ORDER_PAY_DELAY_CHECK（订单支付延迟检查）：
                 *   用户下单 30 分钟后 → 发延迟消息 → 检查是否已支付
                 *   已支付 → 什么都不做；未支付 → 取消订单、释放座位
                 *
                 * detail JSON 反序列化为 TrainOrder（订单对象）
                 */
                case QueueTopic.ORDER_PAY_DELAY_CHECK:
                    TrainOrder trainOrder = JsonMapper.string2Obj(
                            messageBody.getDetail(), new TypeReference<TrainOrder>() {});
                    trainOrderService.delayCheckOrder(trainOrder);
                    break;

                default:
                    log.warn("delay queue receive unknown message, topic:{}, msg:{}",
                            messageBody.getTopic(), message);
                    break;
            }
        } catch (Exception e) {
            log.error("delay queue message handle exception, msg:{}", message, e);
        }
    }
}
