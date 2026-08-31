package com.next.mq;

// Binding / BindingBuilder（绑定 / 绑定构建器）：把 Queue 绑到 Exchange 上，指定 Routing Key
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
// DirectExchange（直连交换机）：延迟交换机，配合 rabbitmq_delayed_message_exchange 插件使用
import org.springframework.amqp.core.DirectExchange;
// Queue（队列）：延迟队列
import org.springframework.amqp.core.Queue;
// @Qualifier（限定符）：多 Bean 同类型时指定注入哪个
import org.springframework.beans.factory.annotation.Qualifier;
// @Bean（声明 Bean）：注册到 Spring 容器
import org.springframework.context.annotation.Bean;
// @c
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 延迟队列配置（Delay = 延迟，RabbitMq = 消息中间件）
 *
 * 和 RabbitMqConfig 的区别：
 *   RabbitMqConfig       → 普通交换机 + 普通队列（即时消费）
 *   RabbitDelayMqConfig  → 延迟交换机 + 延迟队列（延时消费）
 *
 * 延迟交换机特殊之处：
 *   setDelayed(true)：开启延迟模式。消息发到这个交换机时带上 x-delay 头，
 *   RabbitMQ 等 x-delay 毫秒后才投递给绑定的队列。
 *   前提：RabbitMQ 必须安装 rabbitmq_delayed_message_exchange 插件。
 */
@Configuration
public class RabbitDelayMqConfig {

    /**
     * 定义延迟交换机
     *
     * DirectExchange 构造器参数：
     *   ① name = QueueConstants.DELAY_EXCHANGE ("user_exchange")——延迟交换机名
     *   ② durable = true——MQ 重启后交换机还在
     *   ③ autoDelete = false——没有队列绑定时不自动删除
     *
     * setDelayed(true)：标记为延迟交换机，即插即用。
     * 只有带延迟插件的 RabbitMQ 才认这个标记，没插件的会报错。
     */
    @Bean("delayDirectExchange")
    public DirectExchange delayDirectExchange() {
        DirectExchange directExchange = new DirectExchange(QueueConstants.DELAY_EXCHANGE, true, false);
        directExchange.setDelayed(true);     // 开启延迟模式（需 rabbitmq_delayed_message_exchange 插件）
        return directExchange;
    }

    /**
     * 定义延迟队列——延迟交换机插件到期后把消息投递到这里等待消费
     */
    @Bean("delayNotifyQueue")
    public Queue delayNotifyQueue() {
        return new Queue(QueueConstants.DELAY_QUEUE);
    }

    /**
     * 绑定：把延迟队列挂到延迟交换机上，指定路由键
     *
     * 参数说明：
     *   @Qualifier("delayDirectExchange") DirectExchange delayDirectExchange → 注入延迟交换机 Bean
     *   @Qualifier("delayNotifyQueue") Queue delayNotifyQueue → 注入延迟队列 Bean
     *     ▼ 这个就是报错点——原来写 @Qualifier("delayNotifyQueue") @Queue delayNotifyQueue，
     *       @Queue 不是注解而是类名，应该放在类型位（Queue delayNotifyQueue），不能放在注解位
     *
     * binding：delayNotifyQueue → delayDirectExchange（路由键 = user_routing）
     *   发到 user_exchange、routing key = user_routing 的消息 → 进入 user_queue
     */
    @Bean("delayBindingNotify")
    public Binding delayBindingNotify(
            @Qualifier("delayDirectExchange") DirectExchange delayDirectExchange,
            @Qualifier("delayNotifyQueue") Queue delayNotifyQueue) {
        return BindingBuilder.bind(delayNotifyQueue).to(delayDirectExchange)
                .with(QueueConstants.DELAY_ROUTING);
    }

}
