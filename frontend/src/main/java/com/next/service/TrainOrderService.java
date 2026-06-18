package com.next.service;

import com.next.exception.BusinessException;
import com.next.model.TrainOrder;
import com.next.model.TrainOrderDetail;
import com.next.mq.MessageBody;
import com.next.mq.QueueTopic;
import com.next.mq.RabbitMqClient;
import com.next.orderDao.TrainOrderDetailMapper;
import com.next.orderDao.TrainOrderMapper;
import com.next.param.CancelOrderParam;
import com.next.param.PayOrderParam;
import com.next.util.BeanValidator;
import com.next.util.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 订单 Service（TrainOrder = 火车票订单，Service = 业务服务层）
 *
 * 干什么的？
 *   处理订单相关的业务逻辑：查订单列表、支付、取消、延迟检查支付状态。
 *
 * 订单状态码（status 字段）：
 *   10 = 未支付（刚下单，待付款）
 *   20 = 已支付（支付成功，待出行）
 *   30 = 超时取消（30分钟未支付，系统自动取消）
 *   40 = 用户取消（用户主动取消）
 *
 * 和 RabbitMqServer 的协作：
 *   支付成功 → 发 ORDER_PAY_SUCCESS 消息 → MQ 消费者处理出票、发短信
 *   取消订单 → 发 ORDER_CANCEL 消息 → MQ 消费者处理释放座位
 *   超时检查 → 发 ORDER_CANCEL 消息 → MQ 消费者处理释放座位
 */
@Service
@Slf4j
public class TrainOrderService {

    @Resource
    private TrainOrderMapper trainOrderMapper;
    @Resource
    private TrainOrderDetailMapper trainOrderDetailMapper;
    @Resource
    private RabbitMqClient rabbitMqClient;

    /**
     * 延迟检查订单支付状态（DelayCheck = 延迟检查，Order = 订单）
     *
     * 调用链：
     *   用户下单 → RabbitMqClient.sendDelay(msg, 1800000) → 30分钟后消息到达
     *   → RabbitDelayMqServer.receive() → 反序列化 TrainOrder
     *   → 调此方法检查支付状态
     *
     * 逻辑：
     *   ① 根据订单号查数据库最新订单状态（不用 MQ 消息里的过期数据）
     *   ② status=10（未支付）→ 改成 30（超时取消），发 ORDER_CANCEL 消息
     *   ③ 其他状态 → 跳过（已支付或已取消，幂等不重复处理）
     *
     * 注意：此方法不直接释放座位——发 ORDER_CANCEL 消息后，
     * RabbitMqServer 消费时统一处理座位释放，保持解耦。
     *
     * @param trainOrder  MQ 消息里反序列化出的订单对象（含 orderId 等关键字段）
     */
    public void delayCheckOrder(TrainOrder trainOrder) {
        log.info("delay check order:{}", trainOrder);

        // ① 按 orderId 查数据库最新订单——MQ 消息可能延迟送达，
        // 消息里的订单状态可能已经变了（用户可能已支付），必须重新查
        TrainOrder order = trainOrderMapper.findByOrderId(trainOrder.getOrderId());
        if (order == null) {
            log.error("order is null, order:{}", trainOrder);
            return;
        }

        // ② status=10（未支付）→ 超时取消，发 ORDER_CANCEL 消息
        if (order.getStatus() == 10) {
            log.info("order pay expired, force cancel, order:{}", order);
            order.setStatus(30);  // 30 = 超时取消
            trainOrderMapper.updateByPrimaryKeySelective(order);

            MessageBody messageBody = new MessageBody();
            messageBody.setTopic(QueueTopic.ORDER_CANCEL);
            messageBody.setDetail(JsonMapper.obj2String(order));
            rabbitMqClient.send(messageBody);
        }
    }

    /**
     * 获取用户的订单列表
     *
     * @param userId  用户 ID
     * @return        该用户的所有订单（按创建时间倒序）
     */
    public List<TrainOrder> getOrderList(long userId) {
        return trainOrderMapper.getByUserId(userId);
    }

    /**
     * 获取一批订单的详情列表（一笔订单可能含多张票）
     *
     * @param parentOrderIdList  父订单号列表
     * @return                   对应的订单详情列表
     */
    public List<TrainOrderDetail> getOrderDetailList(List<String> parentOrderIdList) {
        return trainOrderDetailMapper.getByParentOrderIdList(parentOrderIdList);
    }

    /**
     * 支付订单（Pay = 支付）
     *
     * 逻辑：
     *   ① 校验参数
     *   ② 查订单是否存在
     *   ③ 校验订单归属（不能支付别人的订单）
     *   ④ 校验订单状态（只有 status=10 未支付才能支付）
     *   ⑤ 更新状态 10→20（已支付）
     *   ⑥ 发 ORDER_PAY_SUCCESS 消息 → 异步出票、发通知
     *
     * @param param   支付参数（含 orderId）
     * @param userId  当前登录用户 ID
     */
    public void payOrder(PayOrderParam param, long userId) {
        BeanValidator.check(param);
        TrainOrder trainOrder = trainOrderMapper.findByOrderId(param.getOrderId());
        if (trainOrder == null) {
            throw new BusinessException("未查询到该订单");
        }
        if (trainOrder.getUserId() != userId) {
            throw new BusinessException("不允许操作他人的订单");
        }
        if (trainOrder.getStatus() != 10) {
            throw new BusinessException("订单不合法，请刷新后操作");
        }
        trainOrder.setStatus(20);  // 20 = 已支付
        trainOrderMapper.updateByPrimaryKeySelective(trainOrder);

        MessageBody messageBody = new MessageBody();
        messageBody.setTopic(QueueTopic.ORDER_PAY_SUCCESS);
        messageBody.setDetail(JsonMapper.obj2String(trainOrder));
        rabbitMqClient.send(messageBody);
    }

    /**
     * 取消订单（用户主动取消，Cancel = 取消）
     *
     * 逻辑：
     *   ① 校验参数
     *   ② 查订单是否存在
     *   ③ 校验订单归属
     *   ④ 校验订单状态（只有 status=20 已支付才能取消——未支付的直接超时取消即可）
     *   ⑤ 校验时间（发车时间已过的不能取消）
     *   ⑥ 更新状态 20→40（用户取消）
     *   ⑦ 发 ORDER_CANCEL 消息 → 异步释放座位
     *
     * @param param   取消订单参数（含 orderId）
     * @param userId  当前登录用户 ID
     */
    public void cancelOrder(CancelOrderParam param, long userId) {
        BeanValidator.check(param);
        TrainOrder trainOrder = trainOrderMapper.findByOrderId(param.getOrderId());
        if (trainOrder == null) {
            throw new BusinessException("未查询到该订单");
        }
        if (trainOrder.getUserId() != userId) {
            throw new BusinessException("不允许操作他人的订单");
        }
        if (trainOrder.getStatus() != 20) {
            throw new BusinessException("订单不合法，请刷新后操作");
        }
        if (trainOrder.getTrainStart().before(new Date())) {
            throw new BusinessException("订单已经过了可取消的时间段");
        }
        trainOrder.setStatus(40);  // 40 = 用户取消
        trainOrderMapper.updateByPrimaryKeySelective(trainOrder);

        MessageBody messageBody = new MessageBody();
        messageBody.setTopic(QueueTopic.ORDER_CANCEL);
        messageBody.setDetail(JsonMapper.obj2String(trainOrder));
        rabbitMqClient.send(messageBody);
    }
}
