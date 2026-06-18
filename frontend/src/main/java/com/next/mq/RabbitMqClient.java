package com.next.mq;

// JsonMapper（JSON 映射工具）：把 MessageBody 对象转成 JSON 字符串再发给 RabbitMQ
import com.next.util.JsonMapper;
// @Slf4j（日志注解）：Lombok，注入 log 对象
import lombok.extern.slf4j.Slf4j;
// AmqpException（AMQP 异常）：RabbitMQ 操作失败时抛的异常
import org.springframework.amqp.AmqpException;
// Message（消息）：Spring AMQP 的消息对象，包含消息体和消息属性
import org.springframework.amqp.core.Message;
// MessageDeliveryMode（消息投递模式）：PERSISTENT = 持久化，NON_PERSISTENT = 非持久化
import org.springframework.amqp.core.MessageDeliveryMode;
// MessagePostProcessor（消息后处理器）：消息发送前做最后修改的回调接口
import org.springframework.amqp.core.MessagePostProcessor;
// CorrelationData（关联数据）：消息确认时用来关联"哪条消息发送成功了/失败了"的标识
import org.springframework.amqp.rabbit.connection.CorrelationData;
// RabbitTemplate（RabbitMQ 模板）：Spring 封装的消息发送工具，一行代码发消息
import org.springframework.amqp.rabbit.core.RabbitTemplate;
// @Component（组件注解）：注册为 Spring Bean
import org.springframework.stereotype.Component;
// @Resource（资源注入）：按名称注入 Bean
import javax.annotation.Resource;
// UUID（通用唯一标识符）：生成全局唯一的随机字符串，给每条消息打上唯一 ID
import java.util.UUID;

/**
 * RabbitMQ 消息发送端（Client = 客户端/发送方，Producer 角色）
 *
 * RabbitMqServer  → 收消息（Consumer，消费者）
 * RabbitMqClient  → 发消息（Producer，生产者）
 *
 * 什么时候调用？
 *   业务 Service 里注入 RabbitMqClient，关键操作完后发消息通知后续处理：
 *
 *   例：用户下单 → 订单入库 → rabbitMqClient.send(消息) → 异步扣库存
 *      用户下单 → 订单入库 → rabbitMqClient.sendDelay(消息, 1800000) → 30分钟后查支付状态
 *
 * 两个发送方法：
 *   send()       → 即时消费（走 COMMON_* 交换机和队列）
 *   sendDelay()  → 延迟消费（走 DELAY_* 交换机和队列，到时间后才进入普通队列被消费）
 */
@Component
@Slf4j
public class RabbitMqClient {

    /**
     * RabbitTemplate：Spring 封装的 RabbitMQ 操作模板
     * 注入原理：Spring Boot 自动配置类检测到 classpath 里的 spring-amqp → 自动建 RabbitTemplate Bean
     * convertAndSend(交换机, 路由键, 消息体) = 发一条消息到指定交换机
     */
    @Resource
    private RabbitTemplate rabbitTemplate;

    // ==================== 即时消息 ====================

    /**
     * 发送即时消息——消息发出去后马上进入普通队列被消费
     *
     * 调用链（send → convertAndSend → RabbitMQ）：
     *   send(MessageBody)                            ← ① 业务方调这个方法
     *     → UUID.randomUUID()                        ← ② 生成消息唯一 ID，方便排查
     *     → new CorrelationData(uuid)                ← ③ 包装关联数据，消息确认时能知道是哪条
     *     → JsonMapper.obj2String(messageBody)       ← ④ MessageBody 对象 → JSON 字符串
     *     → convertAndSend(common_exchange,          ← ⑤ 发到普通交换机
     *           common_routing, jsonStr, ...)          普通路由键 → 普通队列 → RabbitMqServer 收到
     *     → 匿名内部类 postProcessMessage            ← ⑥ 发送前最后一步：设消息属性
     *         → setDeliveryMode(PERSISTENT)           持久化（RabbitMQ 重启后消息还在）
     *
     * @param messageBody  消息体，topic 区分业务类型，detail 装业务数据 JSON
     */
    public void send(MessageBody messageBody) {
        try {
            // UUID.randomUUID() = 随机生成一个全局唯一字符串，如 "a3f2b8c1-..."
            // 给每条消息打上唯一 ID，日志里用这个 ID 串联"发消息 → 收消息"的完整链路
            String uuid = UUID.randomUUID().toString();

            // CorrelationData：消息关联数据，同时开启 confirm 回调时，回调会带回这个对象，
            // 让你知道"哪条消息发送成功/失败了"
            CorrelationData correlationData = new CorrelationData(uuid);

            // convertAndSend（转换并发）：Spring 把 Java 对象转成 RabbitMQ 消息再发送
            // 参数：① 交换机名  ② 路由键  ③ 消息体（JSON 字符串）  ④ 消息后处理器  ⑤ 关联数据
            rabbitTemplate.convertAndSend(
                    QueueConstants.COMMON_EXCHANGE,   // "common_exchange"——普通交换机
                    QueueConstants.COMMON_ROUTING,    // "common_routing"——普通路由键
                    JsonMapper.obj2String(messageBody), // MessageBody → JSON

                    // 匿名内部类（new 接口名 + {} = 当场实现接口，不开新 .java 文件）
                    // MessagePostProcessor = 消息后处理器，消息发送前最后一刻调 postProcessMessage()
                    new MessagePostProcessor() {
                        @Override
                        public Message postProcessMessage(Message message) throws AmqpException {
                            // 设持久化模式：RabbitMQ 重启后消息不丢失，磁盘上还有
                            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                            log.info("message send, {}", message);
                            return message;   // 返回改后的消息对象，框架用它继续发送
                        }
                    },
                    correlationData);  // 关联数据，confirm 回调时会原样带回
        } catch (Exception e) {
            // 发送失败——记录日志后不往上抛，主业务流程不受影响（异步解耦：消息丢了不阻塞主流程）
            log.error("message send exception, msg:{}", messageBody.toString(), e);
        }
    }

    // ==================== 延迟消息 ====================

    /**
     * 发送延迟消息——消息先进入延迟队列挂起，到时间后才投递到普通队列被消费
     *
     * 和 send() 的区别：
     *   ① 走 DELAY_EXCHANGE / DELAY_ROUTING（延迟交换机/路由键，不是普通那套）
     *   ② 调 setDelay(delayMillSeconds) 设延迟时间，RabbitMQ 等这么久才把消息投进普通队列
     *   ③ setDelay() 需要 RabbitMQ 安装 rabbitmq_delayed_message_exchange 插件，
     *      否则消息会被拒绝（没插件不认识 delay 这个属性）
     *
     * 实际场景：
     *   用户下单 → rabbitMqClient.sendDelay(msg, 1800000)
     *   → 30分钟后消息才到 RabbitMqServer → 检查支付状态 → 没付就取消
     *
     * @param messageBody       消息体
     * @param delayMillSeconds  延迟毫秒数（如 1800000 = 30分钟，单位 ms）
     */
    public void sendDelay(MessageBody messageBody, int delayMillSeconds) {
        try {
            // 把延迟时间写进消息体——接收方可以看到这条消息最初设了多少延迟
            messageBody.setDelay(delayMillSeconds);

            String uuid = UUID.randomUUID().toString();
            CorrelationData correlationData = new CorrelationData(uuid);

            rabbitTemplate.convertAndSend(
                    QueueConstants.DELAY_EXCHANGE,    // "user_exchange"——延迟交换机（和即时消息分开发送通道）
                    QueueConstants.DELAY_ROUTING,     // "user_routing"——延迟路由键
                    JsonMapper.obj2String(messageBody),

                    new MessagePostProcessor() {
                        @Override
                        public Message postProcessMessage(Message message) throws AmqpException {
                            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                            // setDelay：设延迟时间。RabbitMQ 插件看到这个值后，等这么久才把消息投递出去
                            message.getMessageProperties().setDelay(delayMillSeconds);
                            log.info("delay message send, {}", message);
                            return message;
                        }
                    },
                    correlationData);
        } catch (Exception e) {
            log.error("delay message send exception, msg:{}", messageBody.toString(), e);
        }
    }
}
