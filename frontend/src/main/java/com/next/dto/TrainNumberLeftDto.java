package com.next.dto;

// @Getter / @Setter（Getter / Setter 注解）：Lombok，编译时自动生成 getXxx() / setXxx() 方法
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
// @ToString（toString 注解）：Lombok，生成 toString() 方法，打印所有字段名=值
import lombok.ToString;

/**
 * 车次余票 DTO（Train = 火车，Number = 车次编号，Left = 剩余的，Dto = Data Transfer Object = 数据传输对象）
 *
 * 干什么的？
 *   用户查票（searchLeftCount）后，ES/Redis 返回的每个车次的余票信息。
 *   前端列出可购车次时，每个车次显示"车次名 + 还剩几张票"。
 *
 * searchLeftCount 流程：
 *   ES 返回满足出发站→到达站的车次列表
 *   → 对每个车次查 Redis 各行程段剩余座位
 *   → 取最小剩余数 → 包装成 TrainNumberLeftDto → 返回前端
 *
 * 字段说明：
 *   id        → 车次表主键 ID（train_number.id）
 *   number    → 车次编号字符串（如 "D9"、"G386"）
 *   leftCount → 该车次最少剩余座位数（各行程段中取最小值，long 类型防止大数值溢出）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor     // 无参构造器（No = 无，Args = Arguments = 参数，Constructor = 构造器）
@AllArgsConstructor    // 全参构造器（All = 全部，三个字段都作为参数）
public class TrainNumberLeftDto {

    /** 车次表主键 ID（int 基本类型，不为 null，默认值 0） */
    private int id;

    /** 车次编号（如 "D9"、"G386"） */
    private String number;

    /** 最少剩余座位数（long 基本类型，因余票数可能很大，用 long 防止 int 溢出） */
    private long leftCount;
}