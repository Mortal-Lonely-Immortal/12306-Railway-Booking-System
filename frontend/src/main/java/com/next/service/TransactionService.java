package com.next.service;

import com.next.model.TrainOrder;
import com.next.model.TrainOrderDetail;
import com.next.orderDao.TrainOrderDetailMapper;
import com.next.orderDao.TrainOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * Transaction（事务）服务 —— 单独拎出来作为一个独立 Bean，
 * 专门处理购票落单（落单 = 持久化订单数据）的事务。
 *
 * <p><b>为什么需要这个类？</b><br>
 * 在 {@link TrainSeatService#grabTicket()} 中，如果直接 {@code this.saveOrder(...)} 调用，
 * Spring AOP 代理（代理 = 拦截方法调用的中间层）拦截不到内部调用（self-invocation = 自调用），
 * {@code @Transactional} 注解不会生效，事务不会开启。
 * 把这个方法放到独立的 Bean 里，从外部注入（注入 = 把依赖对象交给 Spring 容器管理），
 * 调用时就会经过代理对象，事务才能正常生效。</p>
 */
@Service
public class TransactionService {

    @Resource
    private TrainOrderMapper trainOrderMapper;

    @Resource
    private TrainOrderDetailMapper trainOrderDetailMapper;

    /**
     * 保存订单（主订单 + 订单明细），整个操作在一个数据库事务内完成。
     *
     * <p><b>执行顺序：先插明细，再插主订单</b><br>
     * 先 insert 订单明细（order_detail），再 insert 主订单（order）。
     * 这是因为订单明细需要引用主订单的 ID（外键约束 = 子表某字段的值必须在主表主键中存在），
     * 但这里 {@link TrainOrderDetail} 的 ID 是提前生成好的（不是数据库自增），
     * 所以先插哪个都可以。此处先插明细只是一种编码习惯：明细是核心数据，优先落盘（落盘 = 写入磁盘持久化）。</p>
     *
     * <p><b>{@code @Transactional(rollbackFor = Exception.class)}</b><br>
     * {@code rollbackFor = Exception.class} 表示遇到任何异常（包括受检异常 Checked Exception）
     * 都回滚事务。Spring 默认只在运行时异常（RuntimeException）和 Error 时回滚，
     * 而受检异常不会触发回滚。购票场景中任何一步失败都不应该留下脏数据（脏数据 = 部分写入的不完整数据），
     * 所以这里覆盖默认行为，所有异常一律回滚。</p>
     *
     * <p><b>{@code insertSelective} vs {@code insert}</b><br>
     * {@code insertSelective} 只插入非 null 的字段，数据库中有默认值的列可以跳过；
     * 而 {@code insert} 会插入所有字段，null 会把数据库列覆盖为 NULL。
     * 使用 {@code insertSelective} 更安全，可以保留数据库列的默认值。</p>
     *
     * @param trainOrder       主订单对象（订单号、用户 ID、总金额、状态等）
     * @param orderDetailList  订单明细列表（每个乘车人对应一条明细：座位类型、价格、乘车人 ID 等）
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveOrder(TrainOrder trainOrder, List<TrainOrderDetail> orderDetailList) {
        for (TrainOrderDetail orderDetail : orderDetailList) {
            trainOrderDetailMapper.insertSelective(orderDetail);
        }
        trainOrderMapper.insertSelective(trainOrder);
    }
}
