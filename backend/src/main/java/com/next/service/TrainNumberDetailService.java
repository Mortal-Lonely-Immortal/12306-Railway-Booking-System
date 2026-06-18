package com.next.service;

// TrainNumberDetailMapper（车次详情 Mapper）：MBG 生成的数据访问接口，对 train_number_detail 表的增删改查
import com.next.dao.TrainNumberDetailMapper;
// TrainNumberMapper（车次表 Mapper）：数据访问接口，对 train_number 表的增删改查
import com.next.dao.TrainNumberMapper;
// BusinessException（业务异常）：自定义异常，业务规则不通过时抛
import com.next.exception.BusinessException;
// TrainNumber（车次 Model）：对应 train_number 表的一条记录（车次编号、车型等）
import com.next.model.TrainNumber;
// TrainNumberDetail（车次详情 Model）：对应 train_number_detail 表的一条记录（一段行程的出发/到达/耗时等）
import com.next.model.TrainNumberDetail;
// TrainNumberDetailParam（车次详情参数）：前端传来的车次详情 JSON 对象（带 @NotNull @Min 等校验注解）
import com.next.param.TrainNumberDetailParam;
// BeanValidator（Bean 校验器）：执行参数对象上的校验注解，不通过抛 ParamException
import com.next.util.BeanValidator;
// @Service（服务层注解）：Spring 注解，标记这是一个 Service Bean
import org.springframework.stereotype.Service;

// @Resource（资源注入）：Java 标准的依赖注入注解
import javax.annotation.Resource;
// List（有序列表）：Java 集合框架的接口
import java.util.List;

/**
 * 车次详情 Service（TrainNumberDetail = 车次详情 = 一段行程的起止信息）
 *
 * 车次和车次详情的区别：
 *   TrainNumber（车次）      → 一条线路的整体定义，如"G101 次列车，车型为高铁"
 *   TrainNumberDetail（详情）→ 该车次每相邻两站之间的行程段，如"北京→济南""济南→南京""南京→上海"
 *
 * 本 Service 负责 train_number_detail 表的增删查：
 *   查全部、查某车次的所有详情、新增一段行程、删除一段行程
 */
@Service
public class TrainNumberDetailService {

    /** 车次详情 Mapper——操作 train_number_detail 表 */
    @Resource
    private TrainNumberDetailMapper trainNumberDetailMapper;

    /** 车次 Mapper——操作 train_number 表，新增详情后需要更新车次的起止站信息 */
    @Resource
    private TrainNumberMapper trainNumberMapper;

    /** 车站 Service——根据 stationId 查出对应的 cityId */
    @Resource
    private TrainStationService trainStationService;

    /**
     * 查全部车次详情（所有车次的全部行程段）
     */
    public List<TrainNumberDetail> getAll() {
        return trainNumberDetailMapper.getAll();
    }

    /**
     * 新增一段车次行程
     *
     * 流程：
     *   ① Bean 校验参数（trainNumberId、起止站、时间、票价等不能为空）
     *   ② 查车次是否存在 → 不存在抛异常
     *   ③ 查该车次已有的行程段列表
     *   ④ 构建 TrainNumberDetail 对象（Builder 模式），stationIndex 按已有数量自动编号
     *   ⑤ insertSelective 插入数据库
     *   ⑥ 如果当前行程是最后一站（param.end == 1），则更新车次表的整体起止站信息
     *
     * @param param  前端传来的车次详情参数（出发点、到达点、耗时、票价、是否最后一站等）
     */
    public void save(TrainNumberDetailParam param) {
        // 第①步：校验参数
        BeanValidator.check(param);
        // 第②步：查车次是否存在——selectByPrimaryKey（按主键查询）根据 ID 查一条 train_number 记录
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(param.getTrainNumberId());
        if (trainNumber == null) {
            throw new BusinessException("该车次不存在");
        }
        // 第③步：查该车次已有的全部行程段——用于计算 stationIndex（第几段）和后续更新起止站
        List<TrainNumberDetail> detailList = trainNumberDetailMapper.getByTrainNumberId(param.getTrainNumberId());

        // 第④步：构建车次详情对象
        // Builder（建造者模式）：链式调用设值，最后 build() 产出 TrainNumberDetail 对象
        TrainNumberDetail trainNumberDetail = TrainNumberDetail.builder()
            .trainNumberId(param.getTrainNumberId())                              // 所属车次 ID
            .fromStationId(param.getFromStationId())                              // 出发站 ID
            .toStationId(param.getToStationId())                                  // 到达站 ID
            .stationIndex(detailList.size())                                      // 站序（第几段，0 开始）
            .relativeMinute(param.getRelativeMinute())                            // 相对出发时间（距 0:00 的分钟数）
            .waitMinute(param.getWaitMinute())                                    // 在该站等待时间（分钟）
            .money(param.getMoney())                                              // 票价（字符串，如 "553.0"）
            .fromCityId(trainStationService.getCityIdByStationId(param.getFromStationId()))  // 出发站所属城市 ID
            .toCityId(trainStationService.getCityIdByStationId(param.getToStationId()))      // 到达站所属城市 ID
            .build();
        // 第⑤步：插入数据库——insertSelective（选择性插入）只插非 null 字段
        trainNumberDetailMapper.insertSelective(trainNumberDetail);

        // 第⑥步：如果是最后一站，更新车次表的整体起止信息
        // end == 1 表示"这车次的行程已全部添加完毕"→ 把首段的出发站/城市和末段的到达站/城市写入 train_number 表
        if (param.getEnd() == 1) {
            detailList.add(trainNumberDetail);                                      // 把当前段加入列表方便取首尾
            trainNumber.setFromStationId(detailList.get(0).getFromStationId());     // 首段出发站
            trainNumber.setFromCityId(detailList.get(0).getFromCityId());           // 首段出发城市
            // detailList.size() - 1 = 最后一段的索引（列表 0 起始，最后一个元素下标 = size - 1）
            trainNumber.setToStationId(detailList.get(detailList.size() - 1).getToStationId());   // 末段到达站
            trainNumber.setToCityId(detailList.get(detailList.size() - 1).getToCityId());         // 末段到达城市
            // updateByPrimaryKeySelective（按主键选择性更新）：只更新非 null 字段
            trainNumberMapper.updateByPrimaryKeySelective(trainNumber);
        }
    }

    /**
     * 删除一段车次行程
     *
     * @param id  车次详情 ID（train_number_detail 表主键）
     */
    public void delete(int id) {
        trainNumberDetailMapper.deleteByPrimaryKey(id);
    }

}
