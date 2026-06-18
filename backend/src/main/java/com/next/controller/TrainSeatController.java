package com.next.controller;

import com.next.beans.PageQuery;
import com.next.beans.PageResult;
import com.next.common.JsonData;
import com.next.dto.TrainSeatDto;
import com.next.model.TrainSeat;
import com.next.model.TrainStation;
import com.next.param.GenerateTicketParam;
import com.next.param.PublishTicketParam;
import com.next.param.TrainSeatSearchParam;
import com.next.service.TrainSeatService;
import com.next.service.TrainStationService;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
/**
 * 火车座位控制器（Train = 火车，Seat = 座位，Controller = 控制器）
 *
 * 负责座位查询、生成余票、发布票务，所有接口挂在 /admin/train/seat 下。
 * 这是分库分表的核心业务——train_seat 表分散在 5 个库 × 10 张表中。
 */
@Controller                                                       // @Controller：Spring MVC 控制器 Bean
@RequestMapping("/admin/train/seat")                             // @RequestMapping：类级别路径前缀
public class TrainSeatController {

    @Resource                                                     // @Resource：Spring 自动注入 TrainSeatService 实例
    private TrainSeatService trainSeatService;                    // 座位 Service（操作分库分表的 train_seat）

    @Resource                                                     // @Resource：Spring 自动注入 TrainStationService 实例
    private TrainStationService trainStationService;              // 车站 Service（查站名用）

    /**
     * 座位管理列表页（page = 页面）
     * 访问 /admin/train/seat/list.page → 返回 trainSeat.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 /admin/train/seat/list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包盒
        return new ModelAndView("trainSeat");                    // "trainSeat" → Spring 解析为 /WEB-INF/views/trainSeat.jsp
    }

    /**
     * 座位搜索数据（search = 搜索，json = JSON 格式返回）
     *
     * 和 list 的区别：list 是全量返回，search 是带条件分页查询。
     * 前端输入车次编号、出发/到达站等条件 → 后端按条件筛选 → 分页返回。
     *
     * @param param     搜索条件（车次编号、出发站、到达站等，从请求参数自动绑定）
     * @param pageQuery 分页参数（pageNo=第几页, pageSize=每页条数，从请求参数自动绑定）
     */
    @RequestMapping("/search.json")                              // 映射 URL 路径 /admin/train/seat/search.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON
    public JsonData search(TrainSeatSearchParam param, PageQuery pageQuery) {
        int total = trainSeatService.count(param);            // ① 先查符合条件的总记录数（分页需要知道总条数）
        if (total == 0) {                                          // 没数据 → 直接返回空结果（total=0），省掉后续查询
            return JsonData.success(
                PageResult.<TrainSeatDto>builder().total(0).build()); // PageResult.builder() = PageResult 用了 Lombok @Builder，链式构造
        }
        // ② 按分页条件查一页数据
        List<TrainSeat> seatList = trainSeatService.searchList(param, pageQuery);
        if (CollectionUtils.isEmpty(seatList)) {                   // CollectionUtils.isEmpty = Apache Commons 工具，同时判断 null 和空集合
            return JsonData.success(
                PageResult.<TrainSeatDto>builder().total(total).build()); // 总数有但当前页无数据（翻过最后一页）
        }

        // ③ 查全部车站 → 转成 Map<车站ID, 车站名>，方便后面把车站 ID 翻译成站名
        List<TrainStation> stationList = trainStationService.getAll();
        Map<Integer, String> stationMap = stationList.stream()    // stream() = 启动传送带
            .collect(Collectors.toMap(                            // collect = 收集流的结果
                TrainStation::getId,    // key：车站 ID
                TrainStation::getName)); // value：车站名

        // ④ 格式化时间：数据库存的 Date 对象 → 转成 "yyyy-MM-dd HH:mm" 字符串，前端直接显示
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"); // DateTimeFormatter = 时间格式化器（Java 8 新时间 API）
        ZoneId zoneId = ZoneId.systemDefault();                   // ZoneId.systemDefault() = 取系统默认时区（Asia/Shanghai）

        // ⑤ 把每个座位包装成 TrainSeatDto（座位字段 + 站名 + 格式化后的时间），前端一次拿到全部
        List<TrainSeatDto> dtoList = seatList.stream()             // seatList.stream() = 把座位列表转成流
            .map(trainSeat -> {                                    // map = 把流里每个 TrainSeat 转成 TrainSeatDto
                // trainSeat = 当前循环到的座位（相当于 for(TrainSeat ts : seatList) 里的 ts）
                TrainSeatDto dto = new TrainSeatDto();             // 新建 DTO 对象
                dto.setId(trainSeat.getId());                     // 座位主键 ID
                dto.setFromStationId(trainSeat.getFromStationId()); // 出发站 ID（Integer）
                dto.setFromStation(stationMap.get(trainSeat.getFromStationId())); // 通过车站 ID 从 map 取出发站名（String）
                dto.setToStationId(trainSeat.getToStationId());   // 到达站 ID（Integer）
                dto.setToStation(stationMap.get(trainSeat.getToStationId())); // 通过车站 ID 从 map 取到达站名（String）
                dto.setTrainNumberId(trainSeat.getTrainNumberId()); // 车次 ID（分库分表的分片键）
                dto.setTrainNumber(param.getTrainNumber());        // 车次编号（如 "G101"），从搜索参数中取
                // 时间转换：Date → Instant → LocalDateTime → format → String
                //   trainSeat.getTrainStart() 返回 java.util.Date
                //   .toInstant() → java.time.Instant（时间戳）
                //   LocalDateTime.ofInstant(instant, zoneId) → 带时区的日期时间
                //   .format(formatter) → 格式化成字符串 "2025-05-25 08:00"
                dto.setShowStart(LocalDateTime.ofInstant(
                    trainSeat.getTrainStart().toInstant(), zoneId).format(formatter)); // 出发时间（格式化后的字符串）
                dto.setShowEnd(LocalDateTime.ofInstant(
                    trainSeat.getTrainEnd().toInstant(), zoneId).format(formatter));   // 到达时间（格式化后的字符串）
                dto.setStatus(trainSeat.getStatus());              // 座位状态（如：空闲/已售/锁定）
                dto.setSeatLevel(trainSeat.getSeatLevel());        // 座位等级（如：一等座/二等座）
                dto.setCarriageNumber(trainSeat.getCarriageNumber()); // 车厢号（如：3号车厢）
                dto.setRowNumber(trainSeat.getRowNumber());        // 排号（如：第5排）
                dto.setSeatNumber(trainSeat.getSeatNumber());      // 座位号（如：A座/靠窗）
                dto.setMoney(trainSeat.getMoney());                // 票价
                return dto;                                        // 返回包装好的 DTO
            }).collect(Collectors.toList());                       // collect(Collectors.toList()) = 把流收集回 List<TrainSeatDto>

        // PageResult 封装分页结果：data=当前页数据, total=总条数（前端据此渲染分页条）
        return JsonData.success(
            PageResult.<TrainSeatDto>builder().data(dtoList).total(total).build());
    }

    /**
     * 生成余票（generate = 生成）
     *
     * 车次创建后，需要生成对应的座位数据。
     * 根据车次的 seatNum（总座位数）生成每条 seat 记录，并按 trainNumberId 分散到分库分表中。
     *
     * @param param GenerateTicketParam 封装了车次 ID、车厢数等生成条件
     */
    @RequestMapping("/generate.json")
    @ResponseBody
    public JsonData generate(GenerateTicketParam param) {          // GenerateTicketParam = 生成票务参数对象
        trainSeatService.generate(param);                         // 调 Service 层生成余票（涉及分库分表插入）
        return JsonData.success();
    }

    /**
     * 发布票务（publish = 发布）
     *
     * 余票生成后，需要发布才能被用户搜到。
     * 发布操作把座位从"待发布"状态改为"可售"状态。
     *
     * @param param PublishTicketParam 封装了要发布的车次 ID
     */
    @RequestMapping("/publish.json")
    @ResponseBody
    public JsonData publish(PublishTicketParam param) {            // PublishTicketParam = 发布票务参数对象
        trainSeatService.publish(param);                          // 调 Service 层发布票务
        return JsonData.success();
    }
}