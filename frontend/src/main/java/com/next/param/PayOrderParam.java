package com.next.param;

// @Getter / @Setter（Getter / Setter 注解）：Lombok，编译时生成 getXxx() / setXxx()
import lombok.Getter;
import lombok.Setter;
// @ToString（toString 注解）：Lombok，生成 toString()
import lombok.ToString;
// @NotBlank（非空校验注解）：javax.validation 标准注解，字符串不能为 null 且 trim 后不能是 ""
import javax.validation.constraints.NotBlank;

/**
 * 支付入参（Pay = 支付，Order = 订单，Param = Parameter = 入参）
 *
 * 干什么的？
 *   用户在前端订单列表点"去支付" → POST orderId → Controller 用这个 Param 接收
 *   → TrainOrderService.payOrder(param, userId)
 *
 * 逻辑：
 *   前端只需要传 orderId——后端用当前登录用户的 userId 校验订单归属，
 *   防止用户通过改 orderId 支付别人的订单。
 *
 * 和 CancelOrderParam 一样，只有一个 orderId 字段。
 */
@Getter
@Setter
@ToString
public class PayOrderParam {

    /** 订单号——不能为空 */
    @NotBlank(message = "必须指定订单号")
    private String orderId;
}
