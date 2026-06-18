package com.next.param;

// @Getter / @Setter（Getter / Setter 注解）：Lombok，编译时生成 getXxx() / setXxx()
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @Length（长度校验注解）：校验字符串长度是否在 min/max 范围内，@Length(max=8, min=8) = 必须正好8个字符
//   和 @Size 的区别：@Size 也校验长度，但 @Length 是 Hibernate 扩展，@Size 是 JSR-380 标准
import org.hibernate.validator.constraints.Length;
// @NotBlank（非空校验注解）：javax.validation 标准注解，字符串不能为 null 且 trim 后不为 ""
import javax.validation.constraints.NotBlank;

/**
 * 抢票入参（Grab = 抢，Ticket = 票，Param = Parameter = 入参）
 *
 * 干什么的？
 *   用户在前端选好车次、日期、乘车人 → 点"抢票"
 *   → Controller 用这个 Param 接收 JSON → TrainSeatService.grabTicket(param, userId)
 *
 * 调用链：
 *   FrontController → TrainSeatService.grabTicket(param, userId)
 *     → ① 查 ES 找可用座位段
 *     → ② selectOneMatch() 匹配一个可占的座位
 *     → ③ place() 占座（status 1→2）
 *     → ④ saveOrder() 建订单（train_order + train_order_detail）
 *     → ⑤ 发延迟消息（30分钟未付则回滚）
 *     → ⑥ 返回 TrainOrderDto
 *
 * 字段说明：
 *   fromStationId → 出发站 ID（int 基本类型，不为 null，默认值 0——Controller 层应先校验>0）
 *   toStationId   → 到达站 ID
 *   date          → 发车日期（格式 yyyyMMdd，如 "20250525"，@Length 校验刚好 8 位）
 *   number        → 车次编号（如 "D9"、"G386"）
 *   travellerIds  → 乘车人 ID 列表（逗号分隔，如 "1,3,5"，一次可以给多人买票）
 */
@Getter
@Setter
@ToString
public class GrabTicketParam {

    /** 出发站 ID（train_station.id） */
    private int fromStationId;

    /** 到达站 ID（train_station.id） */
    private int toStationId;

    /**
     * 发车日期——格式 yyyyMMdd（如 "20250525" 表示 2025年5月25日）
     * @NotBlank：不能为空且不能是空串
     * @Length(max=8, min=8)：必须正好 8 个字符，防止 "2025-05-25" 或 "2025052" 这种错误格式
     */
    @NotBlank(message = "日期不可以为空")
    @Length(max = 8, min = 8, message = "日期不合法")
    private String date;

    /** 车次编号（如 "D9"、"G386"），不能为空 */
    @NotBlank(message = "车次不可以为空")
    private String number;

    /**
     * 乘车人 ID 列表——逗号分隔的字符串（如 "1,3,5"）
     * 一次抢票可以为多个人同时买票（如给家人一起买），
     * Service 层会按逗号切割 → 逐一查 TrainTraveller 验证 → 建多条 order_detail
     */
    @NotBlank(message = "必须选择乘车人")
    private String travellerIds;
}
