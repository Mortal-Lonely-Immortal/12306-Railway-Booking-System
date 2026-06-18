package com.next.dto;

// TrainNumberDetail：车次详情 Model 类（对应 train_number_detail 表，有 trainNumberId、fromStationId 等数字 ID）
import com.next.model.TrainNumberDetail;
import lombok.Getter;
import lombok.Setter;
// @ToString：Lombok 注解，自动生成 toString()
import lombok.ToString;

/**
 * 车次详情 DTO（返回给前端的数据对象）
 *
 * 和 TrainNumberDto 的模式一样——继承 Model 拿过来所有数据库字段，再加三个展示用的字符串字段。
 *
 * Model 里的字段（继承来的）：
 *   trainNumberId、fromStationId、toStationId → 存的都是数字 ID（如 1、2、3）
 *   前端拿到数字 ID 没法展示，还得再查一次转成"北京""上海"这样的站名
 *
 * DTO 额外加的字段：
 *   fromStation  = 出发站名（把 fromStationId 查 station 表转成了中文名）
 *   toStation    = 到达站名（把 toStationId 转成了中文名）
 *   trainNumber  = 车次编号（如 "G101"，Model 里只有 trainNumberId，这里补上编号字符串）
 *
 * 这样前端拿到一个对象就啥都有了，不用来回查。
 */
@ToString
public class TrainNumberDetailDto extends TrainNumberDetail {

    /** 出发站名，如 "北京"（Model 里是数字 fromStationId，这里转成文字） */
    @Getter
    @Setter
    private String fromStation;

    /** 到达站名，如 "上海" */
    @Getter
    @Setter
    private String toStation;

    /** 车次编号，如 "G101"（Model 里是 trainNumberId，这里查 train_number 表转成编号字符串） */
    @Getter
    @Setter
    private String trainNumber;

}
