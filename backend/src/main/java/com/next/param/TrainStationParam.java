package com.next.param;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 车站参数对象（Station = 车站，Param = 参数）
 *
 * 前端新增/修改车站时传入的 JSON 字段绑定到此对象。
 * 前端表单：车站名称（name）+ 所属城市 ID（cityId）
 *
 * 前端 JSON 示例：
 *   {"id": 1, "name": "北京南站", "cityId": 1}
 */
@Getter
@Setter
@ToString
public class TrainStationParam {

    private Integer id;

    @NotBlank(message = "车站名称不能为空")
    @Length(min = 1, max = 50, message = "车站名称长度需要在1-50个字之间")
    private String name;

    @NotNull(message = "所属城市ID不能为空")
    private Integer cityId;

}
