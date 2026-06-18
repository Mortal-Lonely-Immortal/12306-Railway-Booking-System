package com.next.controller;


import com.next.common.JsonData;
import com.next.dto.TrainNumberDto;
import com.next.model.TrainNumber;
import com.next.model.TrainStation;
import com.next.param.TrainNumberParam;
import com.next.service.TrainNumberService;
import com.next.service.TrainStationService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 车次控制器（Train = 火车，Number = 车次编号，Controller = 控制器）
 *
 * 负责车次管理的增删改查，所有接口挂在 /admin/train/number 下。
 * 和 TrainStationController 的区别：
 *   TrainStationController 挂 /admin/train/station — 车站管理
 *   TrainNumberController   挂 /admin/train/number  — 车次管理
 */
@Controller                                                       // @Controller：Spring MVC 控制器，Spring 启动时扫描并注册
@RequestMapping("/admin/train/number")                           // @RequestMapping：类级别路径前缀，下面所有 URL 都以此为根
public class TrainNumberController {

    @Resource                                                     // @Resource：Spring 自动注入 TrainNumberService 实例
    private TrainNumberService trainNumberService;                // 车次 Service（查车次表 train_number）

    @Resource                                                     // @Resource：Spring 自动注入 TrainStationService 实例
    private TrainStationService trainStationService;              // 车站 Service（查车站表 train_station，取站名用）

    /**
     * 车次列表页（page = 页面）
     * 访问 /admin/train/number/list.page → 返回 trainNumber.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 /admin/train/number/list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包盒
        return new ModelAndView("trainNumber");                  // "trainNumber" → Spring 解析为 /WEB-INF/views/trainNumber.jsp
    }

    /**
     * 车次列表数据（list = 列表，json = JSON 格式返回）
     *
     * 前端 DataTables 通过 AJAX 异步拉取此接口。
     * 核心逻辑：
     *   ① 查出所有车次和所有车站
     *   ② 车站列表 → Map<车站ID, 车站名>，按 ID 快速取站名
     *   ③ 每个车次包装成 TrainNumberDto（车次字段 + 出发/到达站名），前端一次拿到全部
     */
    @RequestMapping("/list.json")                                // 映射 URL 路径 /admin/train/number/list.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON，不跳页面
    public JsonData list() {                                     // JsonData = 项目统一 JSON 返回格式（ret/code/msg/data）
        List<TrainNumber> numberList = trainNumberService.getAll();  // ① 查全部车次（train_number 表）
        List<TrainStation> stationList = trainStationService.getAll(); // ② 查全部车站（train_station 表）

        // ③ 车站列表 → Map<车站ID, 车站名>，方便后面按 ID 直接取站名（O(1) 查找，避免 for 循环嵌套）
        Map<Integer, String> stationMap = stationList.stream()                // stream() = 启动传送带
            .collect(Collectors.toMap(                                        // collect = 收集流的结果
                TrainStation::getId,        // key：车站 ID（方法引用，等价于 s -> s.getId()）
                TrainStation::getName));    // value：车站名（等价于 s -> s.getName()）

        // ④ 把每个车次包装成 TrainNumberDto → DTO 里自带车次字段 + 站名字段，前端一个对象拿到全部
        List<TrainNumberDto> dtoList = numberList.stream()                    // numberList.stream() = 把车次列表转成流
            .map(number -> {                                                  // map = 把流里每个 TrainNumber 转成 TrainNumberDto
                // number = 当前循环到的那个车次（相当于 for(TrainNumber number : numberList) 里的 number）
                TrainNumberDto dto = new TrainNumberDto();                   // 新建 DTO 对象（DTO extends TrainNumber，继承父类所有字段）
                dto.setId(number.getId());                                  // 车次主键 ID
                dto.setFromStationId(number.getFromStationId());            // 出发站 ID（Integer）
                dto.setToStationId(number.getToStationId());                // 到达站 ID（Integer）
                dto.setFromStation(stationMap.get(number.getFromStationId())); // 通过车站 ID 从 map 取出发站名（String）
                dto.setToStation(stationMap.get(number.getToStationId()));     // 通过车站 ID 从 map 取到达站名（String）
                dto.setFromCityId(number.getFromCityId());                  // 出发城市 ID
                dto.setToCityId(number.getToCityId());                      // 到达城市 ID
                dto.setName(number.getName());                              // 车次名称（如 "G101"）
                dto.setTrainType(number.getTrainType());                    // 火车类型（如 "G"=高铁、"D"=动车）
                dto.setType(number.getType());                              // 类型编号（Short）
                dto.setSeatNum(number.getSeatNum());                        // 座位数
                return dto;                                                    // 返回包装好的 DTO，进入流的下一个环节
            }).collect(Collectors.toList());                                   // collect(Collectors.toList()) = 把流收集回 List<TrainNumberDto>
        // 整个流的流程：numberList → stream → map(每个元素转换) → collect(收集) → List<TrainNumberDto>

        return JsonData.success(dtoList);                                  // 把 DTO 列表装进 JsonData.data，返回给前端
    }

    /**
     * 新增车次（save = 保存/新增）
     * Spring 自动将请求参数绑定到 TrainNumberParam 对象各字段
     */
    @RequestMapping("/save.json")
    @ResponseBody
    public JsonData save(TrainNumberParam param) {                 // TrainNumberParam = 车次参数对象（封装前端传来的车次字段）
        trainNumberService.save(param);                            // 调 Service 层保存车次，Service 内部调 Mapper 写数据库
        return JsonData.success();                                 // 保存成功，返回空数据的成功状态
    }

    /**
     * 更新车次（update = 更新/修改）
     * 和 save 共用 TrainNumberParam，通过 param 里的 id 区分是新增还是修改
     */
    @RequestMapping("/update.json")
    @ResponseBody
    public JsonData update(TrainNumberParam param) {
        trainNumberService.update(param);                          // 调 Service 层更新车次
        return JsonData.success();
    }

    @RequestMapping("/delete.json")
    @ResponseBody
    public JsonData delete(@RequestParam("id") Integer id) {
        trainNumberService.delete(id);
        return JsonData.success();
    }

}
