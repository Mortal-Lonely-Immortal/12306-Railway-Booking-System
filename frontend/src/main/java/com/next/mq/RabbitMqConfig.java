package com.next.mq;

// Binding（绑定）：RabbitMQ 的绑定关系对象，把 Queue 绑定到 Exchange 上并指定 Routing Key
import org.springframework.amqp.core.Binding;
// BindingBuilder（绑定构建器）：流式 API 构造 Binding，bind(queue).to(exchange).with(routingKey)
import org.springframework.amqp.core.BindingBuilder;
// DirectExchange（直连交换机）：按 Routing Key 精确匹配投递，非模糊匹配
import org.springframework.amqp.core.DirectExchange;
// Queue（队列）：消息排队等待消费的地方
import org.springframework.amqp.core.Queue;
// @Qualifier（限定符）：当容器里有多个同类型的 Bean 时，用 name 指定注入哪一个
import org.springframework.beans.factory.annotation.Qualifier;
// @Bean（声明 Bean）：把这个方法返回的对象注册到 Spring 容器，name 属性指定 Bean 的名称
import org.springframework.context.annotation.Bean;
// @Configuration（配置类注解）：告诉 Spring 这是一个配置类，里面 @Bean 方法都会在启动时执行
import org.springframework.context.annotation.Configuration;
// @Primary（首选）：多个同类型 Bean 时，没有 @Qualifier 指定时默认选它
import org.springframework.context.annotation.Primary;

/**
 * RabbitMQ 配置类（RabbitMQ = 消息队列中间件，Config = 配置）
 *
 * 干什么的？
 *   Spring Boot 启动时执行所有 @Bean 方法，把返回的 Exchange、Queue、Binding
 *   对象注册到 Spring 容器，同时 RabbitMQ 服务器上也会自动创建对应的交换机和队列。
 *
 * 三个核心组件：
 *   DirectExchange  → 交换机——消息入口，按 Routing Key（路由键）精确匹配投递
 *   Queue           → 队列——消息在此排队等消费者
 *   Binding         → 绑定——把 Queue 绑到 Exchange 上，指定 Routing Key = 匹配条件
 *
 * 配置流程（类比食堂打饭）：
 *   Exchange = 取餐口编号（去几号窗口）
 *   Queue    = 排队通道
 *   Binding  = 放一个指示牌"去3号窗口打饭"
 *
 * @Bean 的 name 属性有什么用？
 *   同一类型可能有多个 Bean（如 directExchange 和 delayedExchange 都是 DirectExchange），
 *   不配 name 的话默认用方法名。注入时通过 @Qualifier("name") 精确定位要哪个。
 *
 * @Primary 什么意思？
 *   如果有多个同类型的 Bean 且注入时没写 @Qualifier → 默认注入 @Primary 标记的那个。
 *   比如 @Resource 直接注入 DirectExchange、没写限定符 → 拿到 directExchange。
 */
@Configuration
public class RabbitMqConfig {

    /**
     * 定义普通交换机（直连交换机 = DirectExchange）
     *
     * DirectExchange 构造器参数（三个）：
     *   ① name     → 交换机名称（QueueConstants.COMMON_EXCHANGE = "common_exchange"）
     *   ② durable  → 持久化（durable = 持久），true = RabbitMQ 重启后交换机还在
     *   ③ autoDelete → 自动删除，false = 没有队列绑定时不自动删除它
     *
     * @Primary：当注入 DirectExchange 时没写 @Qualifier，默认用这个（普通交换机），
     *   因为大部分业务走即时消费，延迟交换机是少数场景
     */
    @Bean("directExchange")
    @Primary
    public DirectExchange directExchange() {
        return new DirectExchange(QueueConstants.COMMON_EXCHANGE, true, false);
    }

    /**
     * 定义普通队列
     *
     * Queue 构造器参数（队列名）：
     *   QueueConstants.COMMON_QUEUE = "common_queue"
     *
     * 不指定 durable 时默认也是持久化的（RabbitMQ 重启后消息不丢）
     */
    @Bean("notifyQueue")
    @Primary
    public Queue notifyQueue() {
        return new Queue(QueueConstants.COMMON_QUEUE);
    }

    /**
     * 绑定：把 Queue 挂到 Exchange 上，指定 Routing Key
     *
     * 参数说明：
     *   @Qualifier("directExchange") → 精确指定：用上面定义的 directExchange 这个 Bean
     *   DirectExchange directExchange → 上面注入的普通交换机对象
     *
     *   @Qualifier("notifyQueue") → 精确指定：用上面定义的 notifyQueue 这个 Bean
     *   Queue notifyQueue          → 上面注入的普通队列对象（原来的 DirectExchange exchange 是错的 ——
     *                                 @Qualifier 指向 Queue 类型但形参声明是 DirectExchange，类型不匹配）
     *
     * BindingBuilder 链式语法（读法：bind → to → with）：
     *   BindingBuilder.bind(notifyQueue)      → 把普通队列拿过来
     *        .to(directExchange)              → 挂到普通交换机上
     *        .with(QueueConstants.COMMON_ROUTING) → 路由键匹配 "common_routing"
     *
     *   效果：发到 common_exchange 交换机、routing key = common_routing 的消息 → 进入 common_queue 队列
     */
    @Bean("bindingNotify")
    @Primary
    public Binding bindingNotify(@Qualifier("directExchange") DirectExchange directExchange,
                                 @Qualifier("notifyQueue") Queue notifyQueue) {
        return BindingBuilder.bind(notifyQueue).to(directExchange).with(QueueConstants.COMMON_ROUTING);
    }
}
