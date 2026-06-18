package com.next.dto;

// TrainOrder（订单模型）：一笔订单的主记录（订单号、金额、状态等）
import com.next.model.TrainOrder;
// TrainOrderDetail（订单详情模型）：一笔订单下的购票明细（每张票一条）
import com.next.model.TrainOrderDetail;
// @Builder（构建器注解）：Lombok，生成 Builder 建造者模式，链式构建对象
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 订单出参 DTO（Train = 火车，Order = 订单，Dto = 数据传输对象）
 *
 * 干什么的？
 *   用户查"我的订单"列表时，每个订单需要同时展示主记录 + 票明细。
 *   TrainOrder 只有订单汇总信息（总金额、下单时间），TrainOrderDetail 才有每张票的详情
 *   （哪站到哪站、座位号、乘车人）。这个 DTO 把两者打包成一个对象返回给前端。
 *
 * 使用场景：
 *   TrainOrderService.getOrderList(userId) → 返回 List<TrainOrderDto>
 *   前端遍历：订单号、金额 → 展开 → 每张票的详情
 *
 * 字段说明：
 *   trainOrder          → 订单主记录（一条，含 orderId / status / totalMoney 等）
 *   trainOrderDetailList → 订票明细列表（多张票，每张一个 TrainOrderDetail）
 */
@Getter
@Setter
@ToString
@Builder               // 支持 TrainOrderDto.builder().trainOrder(...).trainOrderDetailList(...).build()
@NoArgsConstructor
@AllArgsConstructor
public class TrainOrderDto {

    /** 订单主记录——一笔订单对应一条 */
    private TrainOrder trainOrder;

    /** 订票明细列表——一笔订单可以买多张票（多个乘车人），每张票一条详情 */
    private List<TrainOrderDetail> trainOrderDetailList;
}
