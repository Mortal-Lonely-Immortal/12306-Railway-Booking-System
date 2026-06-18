package com.next.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 订单模型（Train = 火车，Order = 订单）
 *
 * 对应 train_order 表的一条记录。
 *
 * 订单状态码（status 字段）：
 *   10 = 未支付（刚下单，待付款）
 *   20 = 已支付（支付成功，待出行）
 *   30 = 超时取消（30分钟未支付，系统自动取消）
 *   40 = 用户取消（用户主动取消）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainOrder {
    private Long id;

    private String orderId;

    private String ticket;

    private Long userId;

    private Integer trainNumberId;

    private Integer fromStationId;

    private Integer toStationId;

    private Date trainStart;

    private Date trainEnd;

    private Integer totalMoney;

    private Integer status;

    private Integer refundStatus;

    private Date createTime;

    private Date expireTime;

    private Date updateTime;
}
