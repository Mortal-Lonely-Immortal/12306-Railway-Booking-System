package com.next.param;

// @Getter / @Setter（Getter / Setter 注解）：Lombok，编译时生成 getXxx() / setXxx()
import lombok.Getter;
import lombok.Setter;
// @ToString（toString 注解）：Lombok，生成 toString()
import lombok.ToString;
// @Length（长度校验注解）：Hibernate 扩展，校验字符串长度 min~max
import org.hibernate.validator.constraints.Length;
// @NotBlank（非空校验注解）：javax.validation 标准注解，字符串不能为 null 且 trim 后不能是 ""
import javax.validation.constraints.NotBlank;

/**
 * 余票查询入参（Search = 搜索，LeftCount = 剩余数量 = 余票数，Param = Parameter = 入参）
 *
 * 干什么的？
 *   用户在首页选出发站、到达站、日期 → 点"查询"
 *   → Controller 用这个 Param 接收 JSON → TrainSeatService.searchLeftCount(param)
 *
 * 和 GrabTicketParam 的区别：
 *   SearchLeftCountParam → 只查余票数（不需要车次和乘车人），3 个字段
 *   GrabTicketParam      → 真正抢票（需要指定车次+乘车人），6 个字段
 *
 * 字段说明：
 *   fromStationId → 出发站 ID
 *   toStationId   → 到达站 ID
 *   date          → 发车日期（yyyyMMdd 格式，@Length 校验刚好 8 位）
 */
@Getter
@Setter
@ToString
public class SearchLeftCountParam {

    /** 出发站 ID（train_station.id） */
    private int fromStationId;

    /** 到达站 ID（train_station.id） */
    private int toStationId;

    /**
     * 发车日期——格式 yyyyMMdd（如 "20250525"）
     * @NotBlank：不能为 null 或空串
     * @Length(max=8, min=8)：必须正好 8 个字符
     */
    @NotBlank(message = "日期不可以为空")
    @Length(max = 10, min = 10, message = "日期不合法")
    private String date;
}
