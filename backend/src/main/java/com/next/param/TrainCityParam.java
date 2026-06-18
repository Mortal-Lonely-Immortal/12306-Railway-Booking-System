package com.next.param;

// @Getter（获取器）：Lombok 注解，给所有字段自动生成 public getXxx() 方法
import lombok.Getter;
// @Setter（设置器）：Lombok 注解，给所有字段自动生成 public setXxx() 方法
import lombok.Setter;
// @ToString（字符串表示）：Lombok 注解，自动生成 toString() 方法，调试时打印对象内容
import lombok.ToString;
// @Length（长度校验）：Hibernate Validator 注解，限制字符串的最大/最小长度
import org.hibernate.validator.constraints.Length;
// @NotBlank（非空校验）：javax 标准校验注解，字符串不能为 null、不能是空串、不能全是空格
import javax.validation.constraints.NotBlank;

/**
 * 城市参数对象（Param = Parameter = 参数）
 *
 * 用途：当接口要新增/修改城市信息（如新增"上海"→"北京"的班次城市），
 * 前端传过来的 JSON 会转成这个对象，然后走 @NotBlank @Length 校验。
 *
 * 和 PageQuery 类似，都是"请求参数包装类"——用对象来接前端的参数，
 * 而不是方法上写一堆零散的 @RequestParam String name, Integer id。
 *
 * 校验规则：
 *   城市名称：不能为空（@NotBlank）、最长 20 个字符（@Length）
 *   城市 ID：没有加校验，因为新增时不传 ID（数据库自增），修改时才传
 *
 * 前端 JSON 示例：
 *   {"id": 1, "name": "北京"}
 */
@Getter             // 生成 getId() getName()
@Setter             // 生成 setId(Integer) setName(String)
@ToString           // 生成 toString()
public class TrainCityParam {

    /** 城市 ID，新增时不传（null），修改时传已有 ID */
    private Integer id;

    /** 城市名称，不能为空，最长 20 字符 */
    @NotBlank(message = "城市名称不能为空")
    @Length(max = 20, message = "城市名称长度不能超过20个字符")
    private String name;

}
