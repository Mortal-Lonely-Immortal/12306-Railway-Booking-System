package com.next.dto;

// DTO（Data Transfer Object）= 数据传输对象，专门用来在层与层之间传递数据
// 和 Param 的区别：Param 是前端→后端（带校验注解），DTO 是后端→前端（挑好字段返回）
import com.next.model.TrainSeat;   // 虽然导入了，但本文件没用到，可能后续扩展预留
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 车站信息 DTO（返回给前端的数据对象）
 *
 * 用途：前端展示车次信息时，后端把 Model（数据库原始数据）包装成 DTO 返回。
 * 和直接返回 Model 的区别：
 *   Model 字段可能很多（id、创建时间、更新时间等），前端不需要那么多；
 *   DTO 挑出前端需要的字段（车次编号、出发/到达站、出发/到达时间），干净清晰。
 *
 * 字段含义：
 *   trainNumber = 车次编号（如 "G101"）
 *   fromStation = 出发站名（如 "北京"）
 *   toStation   = 到达站名（如 "上海"）
 *   showStart   = 出发时间，格式化后的字符串（如 "2025-05-25 08:00"）
 *   showEnd     = 到达时间，格式化后的字符串（如 "2025-05-25 12:00"）
 *
 * 注意：DTO 不需要校验注解（@NotNull 等），因为它是后端自己往里设值的，
 * 不是前端传过来的不可信数据。
 */

@ToString
public class TrainStationDto extends TrainSeat {

    @Getter
    @Setter
    private String trainNumber;    // 车次编号

    @Getter
    @Setter
    private String fromStation;    // 出发站名

    @Getter
    @Setter
    private String toStation;      // 到达站名

    @Getter
    @Setter
    private String showStart;      // 出发时间（格式化后的可读字符串）

    @Getter
    @Setter
    private String showEnd;        // 到达时间（格式化后的可读字符串）

}
