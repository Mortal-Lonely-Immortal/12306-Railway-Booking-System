package com.next.dto;

// TrainOrder（订单模型）：订单主记录
import com.next.model.TrainOrder;
// @Builder（构建器注解）：Lombok，生成 Builder 建造者模式
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 订单扩展出参 DTO（Train = 火车，Order = 订单，Ext = Extended = 扩展的，Dto = 数据传输对象）
 *
 * 和 TrainOrderDto 的区别：
 *   TrainOrderDto    → 订单主记录 + 购票明细列表（查订单详情用）
 *   TrainOrderExtDto → 订单主记录 + 展示增强字段（订单列表页渲染用）
 *
 * 为什么需要这个？
 *   TrainOrder 只有 stationId（站台 ID 数字），没有站名文字。
 *   订单列表页要显示"北京→上海"而不是"1→5"，所以要额外查站名。
 *   还要根据订单状态算按钮显隐（已支付才显示"取消订单"按钮等）。
 *
 * 字段说明：
 *   trainOrder      → 订单主记录（含 orderId / status / totalMoney 等）
 *   fromStationName → 出发站中文名（如 "北京"，不是 ID）
 *   toStationName   → 到达站中文名（如 "上海"，不是 ID）
 *   seatInfo        → 座位信息摘要文本（如 "二等座 3车12排5座"）
 *   showPay         → 是否显示"去支付"按钮（status=10 未支付时 true）
 *   showCancel      → 是否显示"取消订单"按钮（status=20 已支付且未发车时 true）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrainOrderExtDto {

    /** 订单主记录 */
    private TrainOrder trainOrder;

    /** 出发站中文名（由 stationId 转换而来，查 TrainStation 表） */
    private String fromStationName;

    /** 到达站中文名（由 stationId 转换而来，查 TrainStation 表） */
    private String toStationName;

    /** 座位信息摘要（如 "二等座 3车12排5座"，组装自 TrainOrderDetail 的 carriage/row/seat） */
    private String seatInfo;

    /** 是否显示"去支付"按钮——只有 status=10（未支付）时为 true */
    private boolean showPay;

    /** 是否显示"取消订单"按钮——只有 status=20（已支付）且发车时间未到时为 true */
    private boolean showCancel;
}
