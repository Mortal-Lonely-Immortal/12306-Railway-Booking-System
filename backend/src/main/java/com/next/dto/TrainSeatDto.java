package com.next.dto;

// TrainSeat：座位 Model 类（对应 train_seat 表，有 trainNumberId、seatNo、carriage 等字段）
import com.next.model.TrainSeat;
import lombok.Getter;
import lombok.Setter;
// @ToString：Lombok 注解，自动生成 toString()
import lombok.ToString;

/**
 * 座位 DTO（返回给前端的数据对象）
 *
 * extends TrainSeat → 继承 Model 的全部字段（seatNo、carriage、row、seatLevel 等），
 * 再加 5 个字符串字段（车次编号、站名、时间），前端拿到直接展示。
 *
 * Model 里都是数字 ID（trainNumberId、fromStationId 等），
 * DTO 把它们转成可读的字符串（"G101"、"北京"、"2025-05-25 08:00"）。
 */
@ToString
public class TrainSeatDto extends TrainSeat {

    /** 车次编号字符串，如 "G101"（Model 里是 trainNumberId 数字） */
    @Getter
    @Setter
    private String trainNumber;

    /** 出发站名，如 "北京" */
    @Getter
    @Setter
    private String fromStation;

    /** 到达站名，如 "上海" */
    @Getter
    @Setter
    private String toStation;

    /** 出发时间，格式化后的可读字符串，如 "2025-05-25 08:00" */
    @Getter
    @Setter
    private String showStart;

    /** 到达时间，格式化后的可读字符串 */
    @Getter
    @Setter
    private String showEnd;

}
