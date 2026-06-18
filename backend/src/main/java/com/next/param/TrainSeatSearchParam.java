package com.next.param;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @Length（长度校验）：限制字符串长度
import org.hibernate.validator.constraints.Length;
// @NotBlank（非空校验）：String 专用，不能为 null/空串/纯空格
import javax.validation.constraints.NotBlank;
// @NotNull（非空校验）：Integer 等包装类型用，不能为 null
import javax.validation.constraints.NotNull;

// @Max（最大值校验）：限制数字的允许最大值
import javax.validation.constraints.Max;
// @Min（最小值校验）：限制数字的允许最小值
import javax.validation.constraints.Min;

/**
 * 座位搜索参数对象（TrainSeatSearch = 座位搜索）
 *
 * 用途：用户搜索"北京→上海 某车次 的剩余座位"时，前端传来的搜索条件。
 *
 * 和 TrainNumberDetailParam 为什么字段几乎一样？
 *   TrainNumberDetailParam 是"新增车次行程"用的（管理员配置车次经停站），
 *   TrainSeatSearchParam 是"搜索座位"用的（用户查某段行程有哪些座）。
 *   搜索条件恰好就是：哪趟车 + 从哪出发 + 到哪 + 出发时间 + 等待时间 + 价钱，
 *   字段和车次详情一致，所以结构一样。分两个类是因为用途不同、校验规则可能以后会分化。
 *
 * 前端 JSON 示例：
 *   {"trainNumberId": 1, "fromStationId": 1, "toStationId": 2,
 *    "relativeMinute": 120, "waitMinute": 10, "money": "553.0"}
 */
@Getter
@Setter
@ToString
public class TrainSeatSearchParam {

    /** 车次 ID，不能为空 */
    @NotNull(message = "车次不可以为空")
    @Min(1)
    private Integer trainNumberId;

    /** 出发站 ID，不能为空 */
    @NotNull(message = "出发站不可以为空")
    @Min(1)
    private Integer fromStationId;

    /** 到达站 ID，不能为空 */
    @NotNull(message = "到达站不可以为空")
    @Min(1)
    private Integer toStationId;

    /**
     * 相对出发时间（分钟）
     * 同一天内，从 0:00 经过的分钟数
     */
    @NotNull(message = "相对出发时间不可以为空")
    @Min(1)
    private Integer relativeMinute;

    /**
     * 在该站停留等待时间（分钟），可以为 0
     */
    @NotNull(message = "等待时间不可以为空")
    @Min(0)
    private Integer waitMinute;

    /** 这一段行程的票价，不能为空 */
    @NotBlank(message = "座位价钱不可以为空")
    private String money;

    /**
     * 是否该车次的最后一段行程
     * 0 = 后面还有行程（默认），1 = 该车次最后一段
     * 和 TrainNumberDetailParam 的 end 意义相同
     */
    @Min(0)
    @Max(1)
    private Integer end;

    /** 车票编号（日期字符串，如 "20250525"），搜索时可选 */
    private String ticket;

    /** 座位状态：0=空闲 1=已售 2=锁定，搜索时可选 */
    private Integer status;

    /** 车厢号，搜索时可选 */
    private Integer carriageNum;

    /** 排号，搜索时可选 */
    private Integer rowNum;

    /** 座位号，搜索时可选 */
    private Integer seatNum;

    /** 车次编号字符串，如 "G101"，搜索时可选 */
    private String trainNumber;

}
