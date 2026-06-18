package com.next.dto;

// TrainNumber：车次 Model 类（数据库 train_number 表的映射对象，有 id、name、trainType 等字段）
import com.next.model.TrainNumber;
import lombok.Getter;
import lombok.Setter;
// @ToString（字符串表示）：Lombok 注解，自动生成 toString()，打印时能看到所有字段值
import lombok.ToString;

/**
 * 车次 DTO（返回给前端的数据对象）
 *
 * 和 TrainStationDto 的区别：
 *   TrainStationDto → 纯 DTO，自己手动写几个字段
 *   TrainNumberDto  → 继承（extends）TrainNumber Model，拿过来所有字段，再加两个新字段
 *
 * extends TrainNumber 意味着：
 *   TrainNumberDto 自动拥有 TrainNumber 的全部字段（id、name、trainType、type 等），
 *   同时额外加上了 fromStation（出发站名）和 toStation（到达站名）。
 *   这样返回给前端时，一个对象就包含车次信息 + 出发/到达站名，前端不用拼。
 *
 * 为什么用继承而不是重新写字段？
 *   TrainNumber 字段本来就全要返回，继承省去重复声明。DTO 扩展现有 Model 字段时常用这招。
 */
@ToString   // 生成 toString()，包含父类字段 + 自己的 fromStation/toStation
public class TrainNumberDto extends TrainNumber {

    /** 出发站名（TrainNumber 表里没有这个字段，从 station 表关联查出来的） */
    @Getter
    @Setter
    private String fromStation;

    /** 到达站名 */
    @Getter
    @Setter
    private String toStation;

}
