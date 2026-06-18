package com.next.controller;


import com.next.common.JsonData;
import com.next.dto.TrainNumberDetailDto;
import com.next.model.TrainNumber;
import com.next.model.TrainNumberDetail;
import com.next.model.TrainStation;
import com.next.param.TrainNumberDetailParam;
import com.next.service.TrainNumberDetailService;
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
 * 车次详情控制器（Train = 火车，Number = 车次编号，Detail = 详情，Controller = 控制器）
 *
 * 负责车次途经站点的管理（增删查），所有接口挂在 /admin/train/number/numberDetail 下。
 *
 * 业务背景：一个车次（如 G101）会经过多个车站（北京→济南→南京→上海），
 * train_number_detail 表存的就是每个车站的停靠信息（第几站、停几分钟、距起点几分钟、票价等）。
 * 车次详情 = 车次 + 途经站点列表。
 */
@Controller                                                       // @Controller：Spring MVC 控制器 Bean
@RequestMapping("/admin/train/number/numberDetail")              // @RequestMapping：类级别路径前缀
public class TrainNumberDetailController {

    @Resource                                                     // @Resource：Spring 自动注入 TrainNumberDetailService 实例
    private TrainNumberDetailService trainNumberDetailService;    // 车次详情 Service（操作 train_number_detail 表）

    @Resource                                                     // @Resource：Spring 自动注入 TrainStationService 实例
    private TrainStationService trainStationService;              // 车站 Service（查站名用）

    @Resource                                                     // @Resource：Spring 自动注入 TrainNumberService 实例
    private TrainNumberService trainNumberService;                // 车次 Service（查车次名用）

    /**
     * 车次详情列表页（page = 页面）
     * 访问 /admin/train/number/numberDetail/list.page → 返回 trainNumberDetail.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 .../list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包盒
        return new ModelAndView("trainNumberDetail");            // "trainNumberDetail" → Spring 解析为 /WEB-INF/views/trainNumberDetail.jsp
    }

    /**
     * 车次详情列表数据（list = 列表，json = JSON 格式返回）
     *
     * 前端展示途经站点列表，每条记录需要显示：车次名、出发站名、到达站名、停留时间、票价等。
     * 但数据库只存了 ID，这里做了两轮 ID→名字的翻译：
     *   ① stationMap：车站 ID → 车站名（fromStation / toStation）
     *   ② numberMap：车次 ID → 车次名（如 "G101"）
     */
    @RequestMapping("/list.json")                                // 映射 URL 路径 .../list.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON
    public JsonData list() {
        // ① 查全部车次详情（train_number_detail 表：每个车次途经的每个站点一条记录）
        List<TrainNumberDetail> detailList = trainNumberDetailService.getAll();

        // ② 查全部车站 → 转成 Map<车站ID, 车站名>，用于下面的站名翻译
        List<TrainStation> stationList = trainStationService.getAll();
        Map<Integer, String> stationMap = stationList.stream()    // stream() = 启动传送带
            .collect(Collectors.toMap(                            // collect = 收集流的结果
                TrainStation::getId,    // key：车站 ID
                TrainStation::getName)); // value：车站名

        // ③ 查全部车次 → 转成 Map<车次ID, 车次名>，用于下面的车次名翻译
        List<TrainNumber> numberList = trainNumberService.getAll();
        Map<Integer, String> numberMap = numberList.stream()      // stream() = 启动传送带
            .collect(Collectors.toMap(                            // collect = 收集流的结果
                TrainNumber::getId,    // key：车次 ID
                TrainNumber::getName)); // value：车次名（如 "G101"）

        // ④ 把每个详情包装成 TrainNumberDetailDto（详情字段 + 站名 + 车次名）
        List<TrainNumberDetailDto> dtoList = detailList.stream()   // detailList.stream() = 把详情列表转成流
            .map(detail -> {                                       // map = 把每个 TrainNumberDetail 转成 TrainNumberDetailDto
                // detail = 当前循环到的车次详情记录
                TrainNumberDetailDto dto = new TrainNumberDetailDto(); // 新建 DTO 对象
                dto.setId(detail.getId());                         // 详情主键 ID
                dto.setFromStationId(detail.getFromStationId());   // 出发站 ID
                dto.setToStationId(detail.getToStationId());       // 到达站 ID
                dto.setFromStation(stationMap.get(detail.getFromStationId())); // 车站 ID → 出发站名（String）
                dto.setToStation(stationMap.get(detail.getToStationId()));     // 车站 ID → 到达站名（String）
                dto.setFromCityId(detail.getFromCityId());         // 出发城市 ID
                dto.setToCityId(detail.getToCityId());             // 到达城市 ID
                dto.setTrainNumberId(detail.getTrainNumberId());   // 车次 ID
                dto.setTrainNumber(numberMap.get(detail.getTrainNumberId()));  // 车次 ID → 车次名（如 "G101"）
                dto.setStationIndex(detail.getStationIndex());     // 站点序号（第几站，如 1=北京站，2=济南站）
                dto.setRelativeMinute(detail.getRelativeMinute()); // 距起点分钟数（从始发站到本站开了多久）
                dto.setWaitMinute(detail.getWaitMinute());         // 等待分钟数（在本站停多久）
                dto.setMoney(detail.getMoney());                   // 票价（从始发站到本站的票价）
                return dto;                                        // 返回包装好的 DTO
            }).collect(Collectors.toList());                       // collect(Collectors.toList()) = 把流收集回 List
        // 整个流的流程：detailList → stream → map(每个元素转换) → collect(收集) → List<TrainNumberDetailDto>

        return JsonData.success(dtoList);                          // 把 DTO 列表装进 JsonData.data，返回前端
    }

    /**
     * 新增车次详情（save = 保存/新增）
     *
     * 为某个车次添加途经站点信息（如 G101 新增"南京站"停靠点）。
     * Spring 自动将请求参数绑定到 TrainNumberDetailParam 对象各字段。
     */
    @RequestMapping("/save.json")
    @ResponseBody
    public JsonData save(TrainNumberDetailParam param) {           // TrainNumberDetailParam = 车次详情参数对象
        trainNumberDetailService.save(param);                     // 调 Service 层保存，Service 内部调 Mapper 写数据库
        return JsonData.success();
    }

    /**
     * 删除车次详情（delete = 删除）
     *
     * 和 save/update 接口的区别：delete 只传一个 id，不需要整个 Param 对象。
     * @RequestParam("id") 从 URL 的 ?id=xxx 中取值，绑定到 Integer id 参数上。
     */
    @RequestMapping("/delete.json")
    @ResponseBody
    public JsonData delete(@RequestParam("id") Integer id) {       // @RequestParam("id") → 从请求参数中取名为 "id" 的值
        trainNumberDetailService.delete(id);                      // 调 Service 层删除（按主键 ID 删除）
        return JsonData.success();
    }

}
