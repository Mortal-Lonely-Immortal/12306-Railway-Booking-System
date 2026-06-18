package com.next.dto;

import com.next.model.TrainSeat;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 座位回滚 DTO（Rollback = 回滚/撤销，Seat = 座位，Dto = Data Transfer Object = 数据传输对象）
 *
 * 干什么的？
 *   用户下单占座 → 发延迟消息到 RabbitMQ → 超时后消息到达
 *   → RabbitDelayMqServer 把 detail JSON 反序列化成这个 DTO
 *   → 调 TrainSeatService.batchRollbackSeat() 释放座位
 *
 * 字段说明：
 *   trainSeat         → 单个需要回滚的座位（含车厢号/排号/座位号/占座用户ID）
 *   fromStationIdList → 起始站 ID 列表（哪几站开始的行程需要回滚，
 *                        一趟车次的不同行程段共享同一套座位编号）
 *
 * 注意：trainSeat 是单个对象不是 List——每次占座操作只占一个座位，
 * 回滚时也是逐个回滚。如果占座失败需要回滚多个座位，调用方循环调用 batchRollbackSeat。
 */
@Getter
@Setter
@ToString
public class RollbackSeatDto {

    private TrainSeat trainSeat;

    private List<Integer> fromStationIdList;
}
