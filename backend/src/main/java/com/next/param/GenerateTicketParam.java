package com.next.param;

// @Getter / @Setter / @ToString：Lombok 注解，自动生成 getter、setter、toString()
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @NotBlank（非空校验）：String 专用，不能为 null/空串/纯空格
import javax.validation.constraints.NotBlank;
// @NotNull（非空校验）：Integer 等包装类型用，不能为 null
import javax.validation.constraints.NotNull;

/**
 * 生成车票参数对象（GenerateTicket = 生成票）
 *
 * 用途：管理员录入车次行程后，调接口批量生成该车次的座位数据。
 * 比如 G101 北京→上海，中间经停济南、南京，每段行程都要生成对应的 train_seat 记录。
 *
 * 生成时机：车次详情全部配置完后（TrainNumberDetail 的 end=1 了），
 * 管理员点"生成车票"，后端按 TrainTypeSeatConstant 里的布局表，
 * 逐车厢逐排逐座生成 train_seat 记录。
 *
 * 前端 JSON 示例：
 *   {"trainNumberId": 1, "fromTime": "2025-05-25"}
 */
@Getter
@Setter
@ToString
public class GenerateTicketParam {

    /** 车次 ID，关联 train_number 表，不能为空 */
    @NotNull(message = "车次不可以为空")
    private Integer trainNumberId;

    /** 发车日期，如 "2025-05-25"，不能为空 */
    @NotBlank(message = "必须有发车时间")
    private String fromTime;

}
