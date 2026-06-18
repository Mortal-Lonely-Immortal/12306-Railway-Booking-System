package com.next.param;

// @Getter / @Setter / @ToString：Lombok 注解，自动生成 getter、setter、toString()
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @NotBlank（非空校验）：只能用在 String 上，不能为 null、空串、纯空格
import javax.validation.constraints.NotBlank;

// @Max（最大值校验）：限制数字的允许最大值
import javax.validation.constraints.Max;
// @Min（最小值校验）：限制数字的允许最小值
import javax.validation.constraints.Min;
// @NotNull（非空校验）：用在 Integer 等包装类型上，不能为 null（String 用 @NotBlank）
import javax.validation.constraints.NotNull;

/**
 * 车次详情参数对象（TrainNumberDetail = 车次详情）
 *
 * 车次和车次详情的区别：
 *   TrainNumberParam → 车次表本身（车次编号叫什么、什么车型）
 *   TrainNumberDetailParam → 车次的具体行程（从哪出发、到哪、开多久、等多久等）
 *
 * 一条车次可能停多站，每站之间的行程都是一条 Detail。
 * 比如 G101 北京→上海，中间停济南、南京，就有多条 Detail：
 *   北京→济南，济南→南京，南京→上海
 *
 * 前端 JSON 示例：
 *   {"trainNumberId": 1, "fromStationId": 1, "toStationId": 2,
 *    "relativeMinute": 120, "waitMinute": 10, "money": "553.0", "end": 0}
 */
@Getter
@Setter
@ToString
public class TrainNumberDetailParam {

    /** 车次 ID（关联 train_number 表），不能为空，最小值为 1 */
    @NotNull(message = "车次不可以为空")
    @Min(1)
    private Integer trainNumberId;

    /** 出发站 ID（关联 station 表），不能为空，最小值为 1 */
    @NotNull(message = "出发站不可以为空")
    @Min(1)
    private Integer fromStationId;

    /** 到达站 ID（关联 station 表），不能为空，最小值为 1 */
    @NotNull(message = "到达站不可以为空")
    @Min(1)
    private Integer toStationId;

    /**
     * 相对出发时间（分钟）
     * 同一天内，从 0:00 经过的分钟数。如 120 = 02:00，360 = 06:00
     */
    @NotNull(message = "相对出发时间不可以为空")
    @Min(0)
    private Integer relativeMinute;

    /**
     * 在该站停留等待时间（分钟），可以为 0（即停一下立刻走）
     */
    @NotNull(message = "等待时间不可以为空")
    @Min(0)
    private Integer waitMinute;

    /** 这一段行程的票价（字符串，如 "553.0"），不能为空 */
    @NotBlank(message = "座位价钱不可以为空")
    private String money;

    /**
     * 是否最后一站（该车次详情是否全部添加完）
     * 0 = 还有下一段行程需要添加（默认）
     * 1 = 该车次最后一段，后面没了
     */
    @Min(0)
    @Max(1)
    private Integer end;

}