package com.next.controller;

import com.next.mq.MessageBody;
import com.next.mq.QueueTopic;
import com.next.mq.RabbitMqClient;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;

/**
 * MQ 消息队列测试 Controller（MQ = Message Queue = 消息队列，Test = 测试）
 *
 * <p><b>干什么的？</b><br>
 * 提供一个简单的接口验证 RabbitMQ 消息收发是否正常——
 * 发一条普通消息 + 一条延迟消息到队列，看消费者能不能收到。</p>
 *
 * <p><b>RabbitMQ 在本项目中的作用：</b><br>
 * 购票流程涉及多个步骤（占座、生成订单、支付超时检查、取消回滚），
 * 这些步骤需要异步解耦（异步 = 不等结果直接返回，解耦 = A 不直接调 B），
 * RabbitMQ 就是中间的"邮局"——生产者把消息丢到队列，消费者从队列取消息处理。</p>
 *
 * <p><b>消息类型说明：</b><br>
 *   普通消息（send）：发到队列，消费者立即处理。（本项目用于：订单创建通知、支付成功通知）<br>
 *   延迟消息（sendDelay）：发到队列后，过了指定时间才投递给消费者。（本项目用于：订单超时未支付检查）<br>
 *   延迟消息原理——RabbitMQ 用 rabbitmq_delayed_message_exchange 延迟交换机插件 + x-delay 头实现。</p>
 */
@Controller
@RequestMapping("/mq")
public class MqTestController {

    /**
     * RabbitMQ 客户端封装（Rabbit = 兔子，Mq = Message Queue，Client = 客户端）
     *
     * <p>封装了 RabbitTemplate（RabbitMQ 的 Spring 模板类），
     * 对外提供 send（普通发送）和 sendDelay（延迟发送）两个接口，
     * 内部自动处理：消息序列化（对象→JSON）、连接管理、异常日志。</p>
     */
    @Resource
    private RabbitMqClient rabbitMqClient;

    /**
     * 发送测试消息（Send = 发送）
     *
     * <p><b>流程：</b><br>
     *   ① 前端 GET /mq/send.json?message=hello<br>
     *   ② {@link RequestParam @RequestParam("message")}（请求参数绑定）从 URL 里提取 message 参数值<br>
     *   ③ 构造 {@link MessageBody}（消息体 = 消息传输的数据载体）：设 topic（队列主题）+ detail（消息内容）<br>
     *   ④ {@code rabbitMqClient.send(messageBody)} —— 发一条普通消息到队列<br>
     *   ⑤ {@code rabbitMqClient.sendDelay(messageBody, 5 * 1000)} —— 发一条延迟消息，5 秒后才投递<br>
     *   ⑥ 返回 "success"
     *
     * <p><b>{@code 5 * 1000} 为什么这样写？</b><br>
     * sendDelay 第二个参数单位是毫秒（ms）。5 秒 = 5000 毫秒。<br>
     * 写成 {@code 5 * 1000} 而非 {@code 5000}，是为了让代码读者一眼看出"这是 5 秒"，
     * 不用心算 5000ms = ? 秒。（读写比例远高于执行，牺牲一个乘法换可读性）</p>
     *
     * <p><b>消息投递链路：</b><br>
     *   生产者 → RabbitMqClient.send/sendDelay → RabbitTemplate.convertAndSend<br>
     *   → Exchange（交换机 = 邮局分拣中心，按 routing key 分发）<br>
     *   → Queue（队列 = 收件箱，消费者从这里取消息）<br>
     *   → Consumer（消费者 = 订单处理服务，监听队列拿到消息后执行逻辑）</p>
     *
     * @param message  测试消息内容，前端通过 URL 参数 ?message=xxx 传入
     * @return         "success" —— 直接返回字符串不包 JsonData，说明这是临时测试接口不是正式的
     */
    @RequestMapping("/send.json")
    @ResponseBody
    public String send(@RequestParam("message") String message) {
        MessageBody messageBody = new MessageBody();
        messageBody.setTopic(QueueTopic.TEST);               // TEST 主题：测试用，生产环境不会投到这个 topic
        messageBody.setDetail(message);                      // 消息正文（detail = 细节/详细内容）
        rabbitMqClient.send(messageBody);                    // 发普通消息——消费者立即收到
        rabbitMqClient.sendDelay(messageBody, 5 * 1000);     // 发延迟消息——5 秒后投递给消费者
        return "success";
    }
}
