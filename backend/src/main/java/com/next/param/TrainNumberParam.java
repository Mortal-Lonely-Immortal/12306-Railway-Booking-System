package com.next.param;

// @Getter / @Setter / @ToString：Lombok 注解，自动生成 getter、setter、toString()
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @Length（长度校验）：限制字符串长度范围，min=最小长度 max=最大长度
import org.hibernate.validator.constraints.Length;
// @NotBlank（非空校验）：javax 标准版，字符串不能为 null、空串、纯空格
//   注意：这里用了 javax 版而不是 org.hibernate.validator 版（旧的已过时会有横杠）
import javax.validation.constraints.NotBlank;

// @Max（最大值校验）：整数不能超过指定值
import javax.validation.constraints.Max;
// @Min（最小值校验）：整数不能小于指定值
import javax.validation.constraints.Min;

/**
 * 车次参数对象（TrainNumber = 车次，Param = 参数）
 *
 * 用途：新增或修改 train_number 表时接收前端参数。
 * 前端传 JSON → Spring 转成 TrainNumberParam → BeanValidator 校验 → 落库。
 *
 * 和 TrainStationParam 为什么长得一样？
 *   车次表（train_number）和车站表（train_station）字段结构恰好相同，
 *   都有 id、name（编号）、trainType（车型）、type（类型）这几个字段。
 *   虽然字段一样，但分两个类是为了"见名知意"——
 *   TrainStationParam 一看就知道在操作车站，TrainNumberParam 操作的是车次。
 *
 * 前端 JSON 示例：
 *   {"id": 1, "name": "G101", "trainType": "CRH2", "type": 1}
 */
@Getter
@Setter
@ToString
public class TrainNumberParam {

    /** 车次 ID，新增时不传，修改时传已有 ID */
    private Integer id;

    /** 车次编号，如 G101、D311，不能为空，1~20 字符 */
    @NotBlank(message = "车次编号不能为空")
    @Length(min = 1, max = 20, message = "车次编号长度需要在1-20个字之间")
    private String name;

    /** 车型，如 CRH2、CRH5，不能为空 */
    @NotBlank(message = "座位类型不可以为空")
    private String trainType;

    /**
     * 车次类型编号，1~4
     * 1=高铁（G字头） 2=动车（D字头） 3=普快（K字头） 4=其他
     */
    @Min(value = 1, message = "类型不合法")
    @Max(value = 4, message = "类型不合法")
    private Integer type;

    private Integer fromStationId;

    private Integer fromCityId;

    private Integer toStationId;

    private Integer toCityId;

}