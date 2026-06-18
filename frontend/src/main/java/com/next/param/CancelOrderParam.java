package com.next.param;

// @Getter / @Setter（Getter / Setter 注解）：Lombok，编译时生成 getXxx() / setXxx()
import lombok.Getter;
import lombok.Setter;
// @ToString（toString 注解）：Lombok，生成 toString()
import lombok.ToString;
// @NotBlank（非空校验注解）：Hibernate Validator，字符串不能为 null 且 trim 后不能是空串 ""
//   和 @NotNull 的区别：@NotNull 允许 ""（空字符串），@NotBlank 不允许 ""，适合订单号这类必填字段
import javax.validation.constraints.NotBlank;

/**
 * 取消订单入参（Cancel = 取消，Order = 订单，Param = Parameter = 入参）
 *
 * 干什么的？
 *   用户在前端点"取消订单"按钮 → 前端 POST orderId 到后端
 *   → Controller 用这个 Param 接收 → TrainOrderService.cancelOrder(param, userId)
 *
 * 和 SearchLeftCountParam / GrabTicketParam 的区别：
 *   那些查票/抢票参数复杂（多站多日期），这个只有 orderId，最简单的 Param。
 *
 * @NotBlank(message = "必须指定订单号")：
 *   BeanValidator.check(param) 时如果 orderId 为 null 或 "" → 抛异常，消息"必须指定订单号"返回前端。
 *
 *   message = "必须指定订单号" → 校验失败时返回给用户的提示文字，和 ErrorCode 不同，这是参数级别的校验消息。
 */
@Getter
@Setter
@ToString
public class CancelOrderParam {

    /** 订单号——前端传来的要取消的订单编号，不能为空 */
    @NotBlank(message = "必须指定订单号")
    private String orderId;
}
