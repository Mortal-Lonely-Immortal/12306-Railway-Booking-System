package com.next.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 订单详情模型（Train = 火车，Order = 订单，Detail = 明细）
 *
 * 对应 train_order_detail 表的一条记录。
 * 一笔订单（TrainOrder）可以包含多条订单详情（TrainOrderDetail）——
 * 因为一次可以买多张票（多个乘车人），每张票对应一条订单详情。
 *
 * status 字段：
 *   10 = 未支付
 *   20 = 已支付
 *   30 = 已取消（超时）
 *   40 = 已取消（用户主动）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainOrderDetail {
    private Long id;

    private String orderId;

    private String parentOrderId;

    private String ticket;

    private Long userId;

    private Long travellerId;

    private Integer trainNumberId;

    private Integer fromStationId;

    private Integer toStationId;

    private Integer carriageNumber;

    private Integer rowNumber;

    private Integer seatNumber;

    private Integer seatLevel;

    private Date trainStart;

    private Date trainEnd;

    private Integer money;

    private String showNumber;

    private Integer status;

    private Date createTime;

    private Date expireTime;

    private Date updateTime;
}
