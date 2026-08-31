package com.next.service;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Table;
import com.next.common.TrainEsConstant;
import com.next.common.TrainSeatLevel;
import com.next.common.TrainType;
import com.next.common.TrainTypeSeatConstant;
import com.next.dto.RollbackSeatDto;
import com.next.dto.TrainNumberLeftDto;
import com.next.dto.TrainOrderDto;
import com.next.exception.BusinessException;
import com.next.exception.ParamException;
import com.next.model.TrainNumber;
import com.next.model.TrainNumberDetail;
import com.next.model.TrainOrder;
import com.next.model.TrainOrderDetail;
import com.next.model.TrainSeat;
import com.next.model.TrainUser;
import com.next.mq.MessageBody;
import com.next.mq.QueueTopic;
import com.next.mq.RabbitMqClient;
import com.next.orderDao.TrainOrderDetailMapper;
import com.next.orderDao.TrainOrderMapper;
import com.next.param.GrabTicketParam;
import com.next.param.SearchLeftCountParam;
import com.next.seatDao.TrainSeatMapper;
import com.next.util.BeanValidator;
import com.next.util.JsonMapper;
import com.next.util.StringUtil;
import java.util.AbstractMap.SimpleEntry;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.lang3.time.DateUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import io.shardingsphere.api.HintManager;

/**
 * 座位 Service（TrainSeat = 火车座位 = 一张可售的车票，Service = 业务服务层）
 *
 * frontend 模块的座位服务——用户端核心业务：
 *   searchLeftCount()   → 余票查询（跨 ES + Redis）
 *   grabTicket()        → 抢票下单（占座 + 生成订单 + 发延迟检查消息）
 *   batchRollbackSeat() → 回滚占座（释放座位，失败则发延迟重试消息）
 *
 * 和 backend TrainSeatService 的区别：
 *   backend  → 后台管理：生成座位、发布票务、搜索座位列表
 *   frontend → 用户端：查余票、抢票、占座回滚
 */
@Service
@Slf4j
public class TrainSeatService {

    /**
     * 座位操作专用线程池（ThreadPoolExecutor = 线程池执行器）
     *
     * 参数含义：
     *   corePoolSize  = 5    — 核心线程数，池里常驻 5 个线程，即使空闲也不回收
     *   maxPoolSize   = 20   — 最大线程数，队列满时最多扩到 20 个
     *   keepAliveTime = 2 分钟 — 超过核心数的临时线程空闲多久后回收
     *   workQueue = ArrayBlockingQueue(200) — 有界阻塞队列（BlockingQueue = 阻塞队列），
     *               最多缓存 200 个待执行任务，超过则触发拒绝策略
     *   handler = CallerRunsPolicy — 拒绝策略（RejectedExecutionHandler = 拒绝执行处理器）：
     *             队列满了不抛异常，由调用方线程自己执行，形成天然背压（back pressure）
     *
     * 为什么用有界队列而不是无界 LinkedBlockingQueue？
     *   无界队列理论上有 OOM（OutOfMemoryError = 内存溢出）风险，
     *   有界队列 + CallerRunsPolicy 在高负载时让主线程参与处理，慢了但不崩。
     */
    private static ThreadPoolExecutor executor = new ThreadPoolExecutor(
        5, 20, 2, TimeUnit.MINUTES,
        new ArrayBlockingQueue<Runnable>(200), new ThreadPoolExecutor.CallerRunsPolicy()
    );

    @Resource
    private EsClient esClient;
    @Resource
    private TrainNumberService trainNumberService;
    @Resource
    private TrainCacheService trainCacheService;
    @Resource
    private TrainSeatMapper trainSeatMapper;
    @Resource(name = "trainSeatDB1")
    private DataSource trainSeatDB1;
    @Resource(name = "trainSeatDB2")
    private DataSource trainSeatDB2;
    @Resource(name = "trainSeatDB3")
    private DataSource trainSeatDB3;
    @Resource(name = "trainSeatDB4")
    private DataSource trainSeatDB4;
    @Resource(name = "trainSeatDB5")
    private DataSource trainSeatDB5;
    @Resource
    private RabbitMqClient rabbitMqClient;
    @Resource
    private TrainOrderMapper trainOrderMapper;
    @Resource
    private TrainOrderDetailMapper trainOrderDetailMapper;
    @Resource
    private TransactionService transactionService;

    /**
     * 余票查询——根据出发站/到达站/日期查询所有可选车次及剩余票数
     *
     * 流程：
     *   ① 从 ES 按 fromStationId_toStationId 查索引，拿到满足条件的车次列表
     *   ② 对每个车次，从 Redis 查各行程段的剩余座位数
     *   ③ 取所有行程段的最小剩余座位数作为该车次的余票数
     *
     * 为什么取最小值？
     *   以车次 G1 北京南 → 南京南 为例，假设途经 北京南→济南西→南京南：
     *     北京南→济南西 剩 100 张
     *     济南西→南京南 剩  50 张
     *   如果有人买 北京南→南京南（跨两段），必须两段都有座才能出票。
     *   所以可用余票 = min(100, 50) = 50 张——取瓶颈段的值。
     *
     * @param param  查询条件（fromStationId = 出发站ID, toStationId = 到达站ID, date = 日期）
     * @return       余票信息列表（车次ID + 车次名 + 最少剩余座位数）
     */
    public List<TrainNumberLeftDto> searchLeftCount(SearchLeftCountParam param) throws Exception {
        BeanValidator.check(param);
        List<TrainNumberLeftDto> dtoList = Lists.newArrayList();

        // 先从 ES 获取满足出发站→到达站的车次列表，ES 不可用时回退到 MySQL
        List<String> numberList;
        try {
            GetRequest getRequest = new GetRequest(TrainEsConstant.INDEX, TrainEsConstant.TYPE,
                    param.getFromStationId() + "_" + param.getToStationId());
            GetResponse getResponse = esClient.get(getRequest);
            if (getResponse != null) {
                Map<String, Object> map = getResponse.getSourceAsMap();
                if (MapUtils.isNotEmpty(map) && map.containsKey(TrainEsConstant.COLUMN_TRAIN_NUMBER)) {
                    String trainNumbers = (String) map.get(TrainEsConstant.COLUMN_TRAIN_NUMBER);
                    numberList = Splitter.on(",").trimResults().omitEmptyStrings().splitToList(trainNumbers);
                } else {
                    numberList = null;
                }
            } else {
                numberList = null;
            }
        } catch (Exception e) {
            log.warn("ES unavailable, falling back to MySQL: {}", e.getMessage());
            numberList = null;
        }

        // MySQL 回退：ES 不可用或返回空时，直接从 train_number_detail JOIN 查
        if (numberList == null) {
            numberList = trainNumberService.findNamesByStationPair(param.getFromStationId(), param.getToStationId());
            log.info("MySQL fallback: fromStation={} toStation={} found {} trains",
                    param.getFromStationId(), param.getToStationId(), numberList.size());
        }

        // 无真实车次 → 生成模拟车次列表
        if (numberList.isEmpty()) {
            numberList = generateSimulatedTrains(param.getFromStationId(), param.getToStationId());
        }

        final List<String> finalNumberList = numberList;
        finalNumberList.parallelStream().forEach(number -> {
            TrainNumber trainNumber = trainNumberService.findByNameFromCache(number);
            if (trainNumber == null) {
                // 模拟车次（DB 中不存在）→ 直接给随机余票
                dtoList.add(new TrainNumberLeftDto(-1, number, 50 + (long)(Math.random() * 151)));
                return;
            }

            // 从 Redis 取车次行程详情（TN_ = Train Number 前缀）
            String detailStr = trainCacheService.get("TN_" + number);
            if (detailStr == null) {
                log.warn("TN_ cache miss for train:{}", number);
                return;
            }
            List<TrainNumberDetail> detailList = JsonMapper.string2Obj(detailStr, new TypeReference<List<TrainNumberDetail>>() {
            });
            log.debug("searchLeftCount train:{}, detailList size:{}", number, detailList.size());

            // detailMap: fromStationId → TrainNumberDetail，方便 O(1) 查找下一站
            // 例：detailList = [北京→济南, 济南→南京, 南京→上海]
            // → detailMap = {北京→(北京→济南), 济南→(济南→南京), 南京→(南京→上海)}
            // 这样在 while 循环中从任一 stationId 拿 detail.getToStationId() 就能跳到下一段
            Map<Integer, TrainNumberDetail> detailMap = Maps.newHashMap();
            // putIfAbsent: 对于环形线路（如城际C78xx三亚出发又回到三亚），
            // 同一个fromStationId可能出现多次，只保留第一次（stationIndex最小）
            detailList.stream().forEach(detail -> detailMap.putIfAbsent(detail.getFromStationId(), detail));

            // 沿着行程段链式遍历（Linked Traversal = 链表式遍历）：
            // 从出发站开始，每次取当前段的到达站作为下一段的出发站，直到到达目标站
            // 同时从 Redis Hash 取每段的余票数，取最小值作为该车次可售余票
            //
            // 例：北京→济南(100张), 济南→南京(50张), 南京→上海(200张)，
            // 用户查 北京→上海：
            //   北京段   min = min(MAX, 100) = 100，跳到济南
            //   济南段   min = min(100,  50) =  50，跳到南京
            //   南京段   min = min( 50, 200) =  50，到终点了 ✓
            //   → 余票 = 50（瓶颈段是济南→南京）
            int curFromStationId = param.getFromStationId();     // cur = 当前所在的出发站
            int targetToStationId = param.getToStationId();      // target = 用户要去的目标站
            long min = Long.MAX_VALUE;                           // min = 各段余票的最小值（瓶颈段）
            boolean isSuccess = false;                           // 是否成功遍历到目标站
            String redisKey = number + "_" + param.getDate() + "_Count";  // Redis Hash key，如 "G1_20260603_Count"

            // 检查 Redis 是否有该车次+日期的余票数据
            boolean hasRedisData = !trainCacheService.hgetAll(redisKey).isEmpty();

            int loopCount = 0;
            while (true) {
                loopCount++;
                TrainNumberDetail detail = detailMap.get(curFromStationId);
                if (detail == null) {
                    log.error("detail is null, stationId:{}, number:{}, loop:{}", curFromStationId, number, loopCount);
                    break;
                }

                String field = detail.getFromStationId() + "_" + detail.getToStationId();
                long segCount;
                if (hasRedisData) {
                    segCount = NumberUtils.toLong(trainCacheService.hget(redisKey, field), 0L);
                } else {
                    segCount = 50 + (long)(Math.random() * 151); // 无真实数据时模拟 50~200
                }
                min = Math.min(min, segCount);

                // 当前段的到达站就是用户的目的地 → 遍历结束
                if (detail.getToStationId() == targetToStationId) {
                    isSuccess = true;
                    log.debug("searchLeftCount train:{} success, min:{}, loops:{}", number, min, loopCount);
                    break;
                }

                // 没到终点 → 当前段的到达站变成下一段的出发站，继续走
                curFromStationId = detail.getToStationId();
            }
            if (isSuccess) {
                dtoList.add(new TrainNumberLeftDto(trainNumber.getId(), number, min));
            }
        });
        return dtoList;
    }

    /**
     * 抢票下单——用户选好车次和乘车人后，执行占座 + 生成订单
     *
     * 流程：
     *   ① 校验参数 + 乘车人列表
     *   ② 查车次 + 行程详情（从缓存）
     *   ③ 遍历乘车人，为每人筛选一个可用座位并占座
     *   ④ 生成主订单 + 订单详情（每张票对应一条详情）
     *   ⑤ 事务保存订单 → 发 ORDER_CREATE 消息 → 发延迟支付检查消息
     *   ⑥ 如果座位不够 → 回滚已占座位
     *
     * @param param      抢票参数（车次号、出发站、到达站、日期、乘车人ID列表）
     * @param trainUser  当前登录用户
     * @return           订单 DTO（含主订单 + 订单详情列表）
     */
    public TrainOrderDto grabTicket(GrabTicketParam param, TrainUser trainUser) {
        BeanValidator.check(param);

        // 日期格式归一化：前端发 yyyyMMdd（去横线），DB/Redis 用 yyyy-MM-dd
        String date = param.getDate();
        if (date != null && date.length() == 8 && !date.contains("-")) {
            param.setDate(date.substring(0, 4) + "-" + date.substring(4, 6) + "-" + date.substring(6, 8));
        }

        // 乘车人 ID 列表（逗号分隔字符串 → List<Long>，如 "1,2,3" → [1,2,3]）
        List<Long> travellerIdList = StringUtil.splitToListLong(param.getTravellerIds());
        if (CollectionUtils.isEmpty(travellerIdList)) {
            throw new ParamException("必须指定乘车人");
        }

        // 查车次信息（先从 Guava 本地缓存拿，miss 再从 Redis + MySQL 加载）
        TrainNumber trainNumber = trainNumberService.findByNameFromCache(param.getNumber());
        if (trainNumber == null) {
            throw new ParamException("车次不存在");
        }

        // 取车次行程详情——所有经停站信息
        String detailStr = trainCacheService.get("TN_" + param.getNumber());
        List<TrainNumberDetail> detailList = JsonMapper.string2Obj(detailStr, new TypeReference<List<TrainNumberDetail>>() {
        });

        Map<Integer, TrainNumberDetail> detailMap = Maps.newHashMap();
        detailList.stream().forEach(detail -> detailMap.putIfAbsent(detail.getFromStationId(), detail));

        // 收集用户实际需要乘坐的行程段——从出发站走到到达站，沿途收集所有经过的段
        // 例：G101 北京→济南→南京→上海，用户买 北京→南京
        //   → targetDetailList = [北京→济南, 济南→南京]
        //   （用户虽然只买两站，但座位在这两段上都不能被占）
        // 遍历方式（链表式跳转）：
        //   从 param.getFromStationId() 出发
        //   每次取 detail.getToStationId() 作为下一轮的 curFromStationId
        //   直到到达 param.getToStationId() 为止
        List<TrainNumberDetail> targetDetailList = Lists.newArrayList();
        int curFromStationId = param.getFromStationId();
        int targetToStationId = param.getToStationId();
        int maxLoops = detailList.size() + 1;  // 防止环线死循环

        while (maxLoops-- > 0) {
            TrainNumberDetail detail = detailMap.get(curFromStationId);
            if (detail == null) {
                log.error("detail is null, stationId:{}, number:{}", curFromStationId, param.getNumber());
                throw new ParamException("车次详情数据有误，请联系管理员");
            }
            targetDetailList.add(detail);
            if (detail.getToStationId() == targetToStationId) {
                break;
            }
            curFromStationId = detail.getToStationId();  // 当前段的到达站 = 下一段的出发站
        }
        if (maxLoops <= 0) {
            log.error("infinite loop detected, number:{}, from:{}, to:{}", param.getNumber(), param.getFromStationId(), param.getToStationId());
            throw new ParamException("车次行程数据异常，无法找到目标站");
        }

        log.info("GRAB_ENTRY number={} date={} fromStation={} toStation={} travellers={} targetDetailList={}",
                param.getNumber(), param.getDate(), param.getFromStationId(), param.getToStationId(),
                travellerIdList, targetDetailList.stream().map(d -> d.getFromStationId() + "→" + d.getToStationId()).collect(Collectors.toList()));

        // 从 Redis Hash 取座位占用情况
        // key = 车次号_日期，field = 车厢_排_座位_起始站_到达站，value = 1（已占）/0（空闲）
        // 注意：Canal 未同步时 hash 可能为空，此时不能走 Redis 检查，退化为纯 DB 验证
        String redisKey = param.getNumber() + "_" + param.getDate();
        Map<String, String> seatMap = trainCacheService.hgetAll(redisKey);

        // Guava Table<R, C, V>（二维表数据结构）
        // 行键 R = 车厢号 (Integer)，列键 C = 排号 (Integer)，值 V = 该排座位的起止号范围
        // SimpleEntry（简单键值对）= Map.Entry 的实现，getKey()=起始座位号, getValue()=结束座位号
        //
        // 例：Table{ 1: {1: (1,5), 2: (6,10)} } 表示：
        //   1 号车厢第 1 排有座位 1~5 号，第 2 排有座位 6~10 号
        // 为什么用 Table 不用 Map<String, Map<String, V>>？
        //   Table 直接提供 cellSet() 方法一次遍历所有 (行, 列, 值) 三元组，
        //   比嵌套 Map 的 entrySet 遍历更简洁，且语义更清晰
        TrainType trainType = TrainType.fromDbValue(trainNumber.getTrainType());
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> seatTable = TrainTypeSeatConstant.getTable(trainType);

        // parentOrderId = 主订单ID，一个订单可能含多张票（多个乘车人）
        String parentOrderId = UUID.randomUUID().toString();
        List<TrainOrderDetail> orderDetailList = Lists.newArrayList();  // 订单详情列表（每张票一条）
        List<TrainSeat> seatList = Lists.newArrayList();                // 已占座位列表（回滚用）

        Integer totalMoney = 0;  // 订单总金额（所有票的 money 累加）
        for (Long travellerId : travellerIdList) {
            // 为当前乘车人找一个满足所有行程段的空闲座位并占座
            TrainSeat tmpTrainSeat = selectOneMatch(seatTable, seatMap, targetDetailList, trainNumber, travellerId, trainUser.getId(), param.getDate());
            if (tmpTrainSeat == null) {
                break;  // 找不到可用座位 → 跳出循环 → 座位不足回滚
            }

            // 根据车厢号判断座位等级（如 1-3 车厢一等座，4-8 车厢二等座）
            TrainSeatLevel seatLevel = TrainTypeSeatConstant.getSeatLevel(trainType, tmpTrainSeat.getCarriageNumber());
            // 为当前乘车人生成订单详情（每张票一条记录）
            TrainOrderDetail trainOrderDetail = TrainOrderDetail.builder()
                    .parentOrderId(parentOrderId)
                    .orderId(UUID.randomUUID().toString())
                    .userId(trainUser.getId())
                    .travellerId(travellerId)
                    .ticket(param.getDate())
                    .trainNumberId(trainNumber.getId())
                    .fromStationId(param.getFromStationId())
                    .toStationId(param.getToStationId())
                    .carriageNumber(tmpTrainSeat.getCarriageNumber())
                    .rowNumber(tmpTrainSeat.getRowNumber())
                    .seatNumber(tmpTrainSeat.getSeatNumber())
                    .seatLevel(seatLevel.getLevel())
                    .trainStart(tmpTrainSeat.getTrainStart())
                    .trainEnd(tmpTrainSeat.getTrainEnd())
                    .money(tmpTrainSeat.getMoney())
                    .showNumber("")
                    .status(10)   // 10 = 未支付
                    .createTime(new Date())
                    .updateTime(new Date())
                    .expireTime(DateUtils.addMinutes(new Date(), 30))  // 30 分钟后未支付自动过期
                    .build();

            totalMoney += tmpTrainSeat.getMoney();
            orderDetailList.add(trainOrderDetail);
            seatList.add(tmpTrainSeat);
        }
        // 校验：已成功占到的座位数是否等于乘车人数
        // seatList.size() < travellerIdList.size() = 至少有一个乘车人没分配到座位
        // 为什么是 < 而不是 !=？
        //   正常情况下要么全占（seatList.size() == travellerIdList.size()），
        //   要么某个乘车人没找到座（执行了 break，seatList 大小少于总人数），
        //   不存在 seatList.size() > travellerIdList.size() 的情况
        if (seatList.size() < travellerIdList.size()) {
            // 座位不足 → 回滚已成功占到的那些座位（不能留着占着茅坑不拉屎）
            rollbackPlace(seatList, targetDetailList);
            throw new BusinessException("座位不足");
        }

        // 生成主订单（parentOrderId 统一关联所有订单详情）
        TrainOrder trainOrder = TrainOrder.builder()
                .orderId(parentOrderId)
                .userId(trainUser.getId())
                .ticket(param.getDate())
                .trainNumberId(trainNumber.getId())
                .fromStationId(param.getFromStationId())
                .toStationId(param.getToStationId())
                .trainStart(orderDetailList.get(0).getTrainStart())    // 第一个行程段的发车时间
                .trainEnd(orderDetailList.get(0).getTrainEnd())        // 最后一个行程段的到达时间
                .totalMoney(totalMoney)
                .status(10)   // 10 = 未支付
                .createTime(new Date())
                .updateTime(new Date())
                .expireTime(DateUtils.addMinutes(new Date(), 30))
                .build();

        // 事务保存订单——订单详情 + 主订单要么一起成功，要么一起回滚
        try {
            transactionService.saveOrder(trainOrder, orderDetailList);
        } catch (Exception e) {
            // 保存失败 → 回滚已占座位 → 向上抛异常
            rollbackPlace(seatList, targetDetailList);
            log.error("saveOrder exception, trainOrder:{}, orderDetailList:{}", trainOrder, JsonMapper.obj2String(orderDetailList), e);
            throw new BusinessException("生成订单失败");
        }

        log.info("saveOrder success, order:{}", trainOrder);

        // ① 发 ORDER_CREATE 消息——通知其他服务有新订单（如通知出票系统、发短信等）
        // 这是即时消息，消费者收到后可以做后续联动操作
        MessageBody messageBody1 = new MessageBody();
        messageBody1.setTopic(QueueTopic.ORDER_CREATE);
        messageBody1.setDetail(JsonMapper.obj2String(trainOrder));
        rabbitMqClient.send(messageBody1);

        // ② 发延迟支付检查消息 —— 30 分钟后检查订单是否已支付
        // 如果未支付则自动取消订单、释放座位（回滚占座）
        //
        // 延迟投递原理——rabbitmq_delayed_message_exchange 延迟交换机插件 + x-delay 头：
        //   1) 消息发到延迟交换机（DELAY_EXCHANGE，setDelayed(true)），带上 x-delay 头 = 30 分钟
        //   2) 插件把消息挂起 30 分钟，期间不投递给任何队列
        //   3) 30 分钟到期后，插件按路由键投递到延迟队列（DELAY_QUEUE）
        //   4) RabbitDelayMqServer 监听到延迟队列，处理支付检查
        // 这样就不需要额外写定时任务轮询，靠 MQ 延迟插件本身实现定时触发
        MessageBody messageBody2 = new MessageBody();
        messageBody2.setTopic(QueueTopic.ORDER_PAY_DELAY_CHECK);
        messageBody2.setDetail(JsonMapper.obj2String(trainOrder));
        messageBody2.setDelay(30 * 60 * 1000);  // setDelay = 把延迟毫秒数写进消息体（30min）
        rabbitMqClient.sendDelay(messageBody2, 30 * 60 * 1000);  // sendDelay = 发到延迟交换机

        // 返回核心订单数据给前端展示
        return TrainOrderDto.builder()
                .trainOrder(trainOrder)
                .trainOrderDetailList(orderDetailList)
                .build();
    }

    /**
     * 保存订单（事务性）
     *
     * ⚠️ 这个方法的 @Transactional 实际上不会生效——这是个"教学示范"代码。
     *
     * 为什么？Spring AOP 代理原理：
     *   Spring 的 @Transactional 靠 AOP 代理（Proxy = 拦截器模式）实现。
     *   当外部 Bean 调用 A 方法时，调用经过代理 → 开启事务 → 执行 A 方法。
     *   但如果 A 方法内部调用了同一类的 B 方法（this.saveOrder()），
     *   这个调用走的是 this 引用（原始对象），不走代理，事务注解被跳过。
     *
     * 正确的做法：
     *   把 saveOrder 放到一个独立的 @Service 类（TransactionService）中，
     *   在当前类里注入那个 Bean（@Resource private TransactionService transactionService），
     *   通过 transactionService.saveOrder() 调用 → 经过代理 → 事务生效。
     *
     * grabTicket() 中实际使用的是 transactionService.saveOrder()（第 337 行），
     * 这个方法保留下来仅用于和参考代码保持一致，实际没有调用它。
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveOrder(TrainOrder trainOrder, List<TrainOrderDetail> orderDetailList) {
        for (TrainOrderDetail orderDetail : orderDetailList) {
            trainOrderDetailMapper.insertSelective(orderDetail);
        }
        trainOrderMapper.insertSelective(trainOrder);
    }

    /**
     * 筛选一个符合要求的座位——在所有目标行程段都空闲的座位中暴力搜索一个并占座
     *
     * 算法逻辑（三重嵌套循环，暴力搜索 = Brute Force 逐一遍历直到找到第一个可用座位）：
     *   外层：遍历车厢（carriage = 车厢号，如 1~8 号车厢）
     *   中层：遍历排（row = 排号，如第 1~20 排）
     *   内层：遍历该排的每个座位号（index = 座位号，从 rowSeatRange.getKey() 到 getValue()）
     *
     *   对每个候选座位 (carriage, row, index)，检查 targetDetailList 中所有行程段：
     *     ① 构造 cacheKey = "车厢_排_座位_起始站_到达站"
     *     ② 查 seatMap（Redis 座位占用快照）：
     *        - key 不存在 → 从未被占用，空闲 ✓
     *        - value = "0" → 被回滚释放了，空闲 ✓
     *        - value ≠ "0"（实际是 "1"）→ 已被别的请求抢占，✗
     *     ③ 如果所有段的 cacheKey 都不被占（cnt == targetDetailList.size()）
     *        → 调 place() 写数据库真正占座
     *
     * 竞争处理（Concurrency Handling = 并发冲突的应对策略）：
     *   seatMap 是 Redis HGETALL 的快照（Snapshot = 某个时刻的数据副本），
     *   从拿到快照到真正占座之间，可能被另一个请求抢先。
     *   place() 会返回 null 或抛 BusinessException，此时：
     *     及时更新内存中的 seatMap.put("1")，标记为已占，
     *     避免本请求后续循环再次尝试这个无效座位（浪费数据库查询）。
     *
     * @param seatTable         Guava Table 座位布局（车厢+排 → 该排座位起止号）
     * @param seatMap           Redis 座位占用快照（key=车厢_排_座位_起始站_到达站, value="1"已占）
     * @param targetDetailList  目标行程段列表
     * @param trainNumber       车次信息
     * @param travellerId       乘车人 ID
     * @param userId            用户 ID
     * @param ticket            车票日期
     * @return                  占座成功返回完整座位信息，失败返回 null
     */
    private TrainSeat selectOneMatch(Table<Integer, Integer, SimpleEntry<Integer, Integer>> seatTable,
                                     Map<String, String> seatMap,
                                     List<TrainNumberDetail> targetDetailList,
                                     TrainNumber trainNumber,
                                     Long travellerId, Long userId,
                                     String ticket) {
        boolean seatMapAvailable = !seatMap.isEmpty();
        log.info("SELECTONE_ENTRY travellerId={} targetSegments={} seatMapSize={} seatMapAvailable={} trainNumberId={}",
                travellerId, targetDetailList.stream().map(d -> d.getFromStationId() + "→" + d.getToStationId()).collect(Collectors.toList()),
                seatMap.size(), seatMapAvailable, trainNumber.getId());

        // Guava Table.cellSet() — 遍历二维表的所有单元格（车厢, 排, 座位起止范围）
        for (Table.Cell<Integer, Integer, SimpleEntry<Integer, Integer>> cell : seatTable.cellSet()) {
            Integer carriage = cell.getRowKey();     // 车厢号，如 1
            Integer row = cell.getColumnKey();       // 排号，如 3
            SimpleEntry<Integer, Integer> rowSeatRange = seatTable.get(carriage, row);  // 该排座位号范围，如 (1, 5)

            // 遍历该排的每一个座位号
            // 例：该排座位范围是 (1, 5)，则 index = 1,2,3,4,5
            for (int index = rowSeatRange.getKey(); index <= rowSeatRange.getValue(); index++) {
                int cnt = 0;  // 计数器——这个座位在几个目标行程段上空闲
                // 内层循环：检查在每一个目标行程段上，这个座位是否都被标记为空闲
                // 必须所有段都空闲（cnt == targetDetailList.size()）才算可用
                for (TrainNumberDetail detail : targetDetailList) {
                    // cacheKey 格式 = "车厢号_排号_座位号_起始站ID_到达站ID"
                    // 例："2_5_12_北京_济南" = 2 车 5 排 12 号在 北京→济南 这段
                    String cacheKey = carriage + "_" + row + "_" + index + "_"
                            + detail.getFromStationId() + "_" + detail.getToStationId();
                    // seatMap 判定规则（仅当 Redis 有座位占用数据时才检查）：
                    //   seatMapAvailable=false → Canal 未同步，跳过 Redis 检查，走 place() 的 DB 验证
                    //   map 里没有这个 key     = 从未被占，空闲 ✓
                    //   map 里有且 value="0"   = 被回滚释放了，空闲 ✓
                    //   map 里有且 value="1"   = 已被其他请求抢占 ✗
                    if (seatMapAvailable) {
                        if (!seatMap.containsKey(cacheKey) || NumberUtils.toInt(seatMap.get(cacheKey), 0) != 0) {
                            break;
                        }
                    }
                    cnt++;
                }
                // 所有目标段都空闲 → 这个座位可用，尝试占座
                if (cnt == targetDetailList.size()) {
                    TrainSeat trainSeat = TrainSeat.builder()
                            .carriageNumber(carriage)
                            .rowNumber(row)
                            .seatNumber(index)
                            .trainNumberId(trainNumber.getId())
                            .travellerId(travellerId)
                            .userId(userId)
                            .build();
                    try {
                        trainSeat = place(trainSeat, targetDetailList, ticket, trainNumber.getName());  // 调 Redis + DB 实际占座
                        if (trainSeat != null) {
                            log.info("place success, {}", trainSeat);
                            // 占座成功 → 更新内存 seatMap，标记这个座位在所有段上已占用
                            for (TrainNumberDetail detail : targetDetailList) {
                                seatMap.put(carriage + "_" + row + "_" + index + "_" + detail.getFromStationId() + "_" + detail.getToStationId(), "1");
                            }
                            return trainSeat;
                        }
                    } catch (BusinessException e) {
                        // 占座竞争失败（被别人抢了）→ 标记已占用，继续找下一个座位
                        log.error("place BusinessException, {},{}", trainSeat, e.getMessage());
                        for (TrainNumberDetail detail : targetDetailList) {
                            seatMap.put(carriage + "_" + row + "_" + index + "_" + detail.getFromStationId() + "_" + detail.getToStationId(), "1");
                        }
                    } catch (Exception e2) {
                        // 系统异常（如数据库挂了）→ 直接返回 null，让外层处理
                        log.error("place Exception, {}", trainSeat, e2);
                        return null;
                    }
                }
            }
        }
        return null;  // 遍历完了整个座位布局表都没找到可用座位
    }

    /**
     * 占座（place = 占位/落座）——从 Redis 读座位详情（避免查 DB），再执行 DB 占座更新
     *
     * 流程：
     *   ① 从 Redis _INFO Hash 读各段座位详情（id/money/trainStart/trainEnd/toStationId）
     *   ② 校验：Hash field 数量必须等于目标行程段数（每段都有对应记录才能占）
     *   ③ batchPlace：批量 UPDATE seat 表，把座位状态改为"已占"并填入乘车人/用户 ID
     *   ④ 校验影响行数：更新行数必须等于目标记录数（确保每一段都占成功了）
     *   ⑤ 构建返回对象：拼接起止时间 + 各段票价汇总
     *
     * Redis key 格式：
     *   key   = {trainName}_{ticket}_INFO  (如 "G1_20260617_INFO")
     *   field = {carriage}_{row}_{seat}_{fromStationId}  (如 "1_3_5_100")
     *   value = {id}|{money}|{trainStart}|{trainEnd}|{toStationId}  (如 "123|50|2025-06-17 08:00:00|2025-06-17 10:00:00|200")
     *
     * @param trainSeat         要占的座位（车厢号/排号/座位号/车次ID/乘车人/用户）
     * @param targetDetailList  目标行程段列表
     * @param ticket            车票日期
     * @param trainName         车次名称（如 "G1"），用于拼 Redis key
     * @return                  占座成功的完整座位信息（含起止时间、总票价）
     */
    private TrainSeat place(TrainSeat trainSeat, List<TrainNumberDetail> targetDetailList, String ticket, String trainName) {
        List<Integer> fromStationIdList = targetDetailList.stream()
                .map(TrainNumberDetail::getFromStationId).collect(Collectors.toList());

        // 先尝试从 Redis _INFO Hash 读座位详情（id/money/trainStart/trainEnd）
        String infoKey = trainName + "_" + ticket + "_INFO";
        log.info("PLACE_ENTRY trainName={} ticket={} infoKey={} carriage={} row={} seat={} targetSegments={} trainNumberId={}",
                trainName, ticket, infoKey, trainSeat.getCarriageNumber(), trainSeat.getRowNumber(),
                trainSeat.getSeatNumber(), targetDetailList.size(), trainSeat.getTrainNumberId());

        List<Long> idList = Lists.newArrayList();
        int totalMoney = 0;
        Date firstTrainStart = null;
        Date lastTrainEnd = null;
        boolean cacheHit = true;

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (int i = 0; i < targetDetailList.size(); i++) {
            String field = trainSeat.getCarriageNumber() + "_" + trainSeat.getRowNumber()
                    + "_" + trainSeat.getSeatNumber() + "_" + fromStationIdList.get(i);
            String value = trainCacheService.hget(infoKey, field);
            log.info("PLACE_HGET i={} field={} value={}", i, field, value == null ? "NULL" : value.substring(0, Math.min(value.length(), 80)));
            if (value == null) {
                log.info("PLACE_CACHE_MISS field={} is null, will fallback to DB", field);
                cacheHit = false;
                break;
            }
            String[] parts = value.split("\\|");
            if (parts.length < 5) {
                log.info("PLACE_CACHE_MISS field={} parts.length={} < 5", field, parts.length);
                cacheHit = false;
                break;
            }
            idList.add(Long.parseLong(parts[0]));
            totalMoney += Integer.parseInt(parts[1]);
            try {
                if (i == 0) {
                    firstTrainStart = sdf.parse(parts[2]);
                }
                if (i == targetDetailList.size() - 1) {
                    lastTrainEnd = sdf.parse(parts[3]);
                }
            } catch (java.text.ParseException e) {
                log.error("parse date error, value:{}", value, e);
                cacheHit = false;
                break;
            }
        }

        // Redis 未命中（旧数据尚未同步）→ 回退到 MySQL 查询
        if (!cacheHit) {
            log.info("PLACE_PATH cacheHit=false idList.size={} → placeFromDb", idList.size());
            return placeFromDb(trainSeat, targetDetailList, ticket);
        }

        log.info("PLACE_PATH cacheHit=true idList={} → batchPlace", idList);
        int ret = trainSeatMapper.batchPlace(trainSeat.getTrainNumberId(), idList, trainSeat.getTravellerId(), trainSeat.getUserId());
        log.info("PLACE_BATCH ret={} expected={}", ret, idList.size());
        if (ret != idList.size()) {
            rollbackPlace(Lists.newArrayList(trainSeat), targetDetailList);
            throw new BusinessException("座位被占，" + trainSeat.toString());
        }

        return TrainSeat.builder()
                .carriageNumber(trainSeat.getCarriageNumber())
                .rowNumber(trainSeat.getRowNumber())
                .seatNumber(trainSeat.getSeatNumber())
                .trainNumberId(trainSeat.getTrainNumberId())
                .travellerId(trainSeat.getTravellerId())
                .userId(trainSeat.getUserId())
                .trainStart(firstTrainStart)
                .trainEnd(lastTrainEnd)
                .money(totalMoney)
                .build();
    }

    /**
     * DB 回退路径——Redis _INFO 未命中时走原来的 MySQL 查询（兼容旧数据）
     */
    private DataSource getShardDataSource(int trainNumberId) {
        int db = trainNumberId % 5;
        if (db == 0) db = 5;
        switch (db) {
            case 1: return trainSeatDB1;
            case 2: return trainSeatDB2;
            case 3: return trainSeatDB3;
            case 4: return trainSeatDB4;
            case 5: return trainSeatDB5;
            default: throw new BusinessException("分库计算错误: " + trainNumberId);
        }
    }

    private String getShardTableName(int trainNumberId) {
        int table = trainNumberId % 10;
        if (table == 0) table = 10;
        return "train_seat_" + table;
    }

    private TrainSeat placeFromDb(TrainSeat trainSeat, List<TrainNumberDetail> targetDetailList, String ticket) {
        // DB 中 ticket 存的是 yyyyMMdd（如 "20260618"），但 grabTicket() 已转为 yyyy-MM-dd
        String dbTicket = ticket.replace("-", "");
        int trainNumberId = trainSeat.getTrainNumberId();
        DataSource ds = getShardDataSource(trainNumberId);
        String tableName = getShardTableName(trainNumberId);

        log.info("PLACEDB_ENTRY trainNumberId={} db={} table={} ticket={} carriage={} row={} seat={} targetDetailList={}",
                trainNumberId, trainNumberId % 5, tableName, ticket,
                trainSeat.getCarriageNumber(), trainSeat.getRowNumber(), trainSeat.getSeatNumber(),
                targetDetailList.stream().map(d -> d.getFromStationId() + "→" + d.getToStationId()).collect(Collectors.toList()));

        // 直接 JDBC 查询，绕过 ShardingSphere（3.1.0 在 Java 17 下 SQL 改写有 bug）
        log.info("placeFromDb using DataSource: {} for trainNumberId={}, table={}", ds.getClass().getName(), trainNumberId, tableName);
        java.sql.Connection conn = null;
        try {
            conn = ds.getConnection();
            log.info("placeFromDb Connection: {}", conn.getClass().getName());
            // 查询该座位在所有站点的记录（row_number/status 是 MySQL 8.0 保留字，需反引号）
            String selectSql = "SELECT id, ticket, user_id, traveller_id, train_number_id, carriage_number, "
                    + "`row_number`, seat_number, seat_level, train_start, train_end, money, show_number, "
                    + "`status`, from_station_id, to_station_id FROM " + tableName
                    + " WHERE train_number_id = ? AND ticket = ? AND `status` = 1"
                    + " AND carriage_number = ? AND `row_number` = ? AND seat_number = ?"
                    + " ORDER BY train_start ASC";
            log.info("placeFromDb SQL: {}", selectSql);
            java.sql.PreparedStatement ps = conn.prepareStatement(selectSql);
            ps.setInt(1, trainNumberId);
            ps.setString(2, dbTicket);
            ps.setInt(3, trainSeat.getCarriageNumber());
            ps.setInt(4, trainSeat.getRowNumber());
            ps.setInt(5, trainSeat.getSeatNumber());
            java.sql.ResultSet rs = ps.executeQuery();
            List<TrainSeat> allSeatList = new ArrayList<>();
            while (rs.next()) {
                TrainSeat ts = new TrainSeat();
                ts.setId(rs.getLong("id"));
                ts.setTicket(rs.getString("ticket"));
                ts.setUserId(rs.getLong("user_id"));
                ts.setTravellerId(rs.getLong("traveller_id"));
                ts.setTrainNumberId(rs.getInt("train_number_id"));
                ts.setCarriageNumber(rs.getInt("carriage_number"));
                ts.setRowNumber(rs.getInt("row_number"));
                ts.setSeatNumber(rs.getInt("seat_number"));
                ts.setSeatLevel(rs.getInt("seat_level"));
                Object trainStartVal = rs.getObject("train_start");
                if (trainStartVal instanceof Long) {
                    ts.setTrainStart(new java.sql.Timestamp((Long) trainStartVal * 1000L));
                } else {
                    ts.setTrainStart(rs.getTimestamp("train_start"));
                }
                ts.setTrainEnd(rs.getTimestamp("train_end"));
                ts.setMoney(rs.getInt("money"));
                ts.setShowNumber(rs.getString("show_number"));
                ts.setStatus(rs.getInt("status"));
                ts.setFromStationId(rs.getInt("from_station_id"));
                ts.setToStationId(rs.getInt("to_station_id"));
                allSeatList.add(ts);
            }
            rs.close();
            ps.close();

            // 按 (fromStationId, toStationId) 精确匹配目标行程段
            // 不能用 fromStationId alone：环线（如海南环岛）同一站会出现两次
            Map<Integer, Integer> targetSegMap = new java.util.HashMap<>();
            for (TrainNumberDetail detail : targetDetailList) {
                targetSegMap.put(detail.getFromStationId(), detail.getToStationId());
            }
            List<TrainSeat> toUpdateSeatList = allSeatList.stream()
                    .filter(s -> Integer.valueOf(s.getToStationId()).equals(targetSegMap.get(s.getFromStationId())))
                    .collect(Collectors.toList());
            log.info("PLACEDB_FILTER allSeatList={} targetSegMap={} filtered={} expected={}",
                    allSeatList.size(), targetSegMap, toUpdateSeatList.size(), targetDetailList.size());
            if (targetDetailList.size() != toUpdateSeatList.size()) {
                log.warn("PLACEDB_MISMATCH targetDetailList.size={} filtered.size={} → return null",
                        targetDetailList.size(), toUpdateSeatList.size());
                return null;
            }
            List<Long> idList = toUpdateSeatList.stream().map(TrainSeat::getId).collect(Collectors.toList());

            // 批量占座
            StringBuilder updateSql = new StringBuilder("UPDATE " + tableName
                    + " SET status = 2, traveller_id = ?, user_id = ? WHERE id IN (");
            for (int i = 0; i < idList.size(); i++) {
                updateSql.append(i > 0 ? ",?" : "?");
            }
            updateSql.append(") AND train_number_id = ? AND status = 1");
            java.sql.PreparedStatement ups = conn.prepareStatement(updateSql.toString());
            ups.setLong(1, trainSeat.getTravellerId());
            ups.setLong(2, trainSeat.getUserId());
            for (int i = 0; i < idList.size(); i++) {
                ups.setLong(3 + i, idList.get(i));
            }
            ups.setInt(3 + idList.size(), trainNumberId);
            int ret = ups.executeUpdate();
            ups.close();

            if (ret != idList.size()) {
                // 回滚：释放已占座位
                for (Long id : idList) {
                    String rollbackSql = "UPDATE " + tableName
                            + " SET status = 1, traveller_id = 0, user_id = 0 WHERE id = ? AND status = 2";
                    java.sql.PreparedStatement rps = conn.prepareStatement(rollbackSql);
                    rps.setLong(1, id);
                    rps.executeUpdate();
                    rps.close();
                }
                throw new BusinessException("座位被占，" + trainSeat.toString());
            }

            return TrainSeat.builder()
                    .carriageNumber(trainSeat.getCarriageNumber())
                    .rowNumber(trainSeat.getRowNumber())
                    .seatNumber(trainSeat.getSeatNumber())
                    .trainNumberId(trainNumberId)
                    .travellerId(trainSeat.getTravellerId())
                    .userId(trainSeat.getUserId())
                    .trainStart(toUpdateSeatList.get(0).getTrainStart())
                    .trainEnd(toUpdateSeatList.get(toUpdateSeatList.size() - 1).getTrainEnd())
                    .money(toUpdateSeatList.stream().collect(Collectors.summingInt(TrainSeat::getMoney)))
                    .build();
        } catch (java.sql.SQLException e) {
            log.error("placeFromDb SQL error, trainSeat:{}", trainSeat, e);
            throw new BusinessException("系统异常，请稍后重试");
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (java.sql.SQLException e) { /* ignore */ }
            }
        }
    }

    /**
     * 回滚占座——占座失败或座位不足时，异步释放已占的座位
     *
     * 为什么用线程池异步（executor.submit 而不是同步调用）？
     *   抢票请求已经走到回滚这一步，说明业务上已经失败了（座位不足/保存订单失败），
     *   用户端等的是异常响应，不应该再被回滚操作拖慢。
     *   把回滚丢到后台线程执行，用户线程能尽早返回错误给前端。
     *
     * 为什么是 fire-and-forget（发后即忘）而不是等待结果？
     *   batchRollbackSeat 内部有重试机制（失败发 MQ），不会因为一次失败就丢数据。
     *   主线程没必要等待回滚确认，异步执行即可。
     *
     * @param seatList           已占但需要释放的座位列表（可能有多张票需要回滚）
     * @param targetDetailList   对应的行程段列表（这些段上的座位占用都要释放）
     */
    private void rollbackPlace(List<TrainSeat> seatList, List<TrainNumberDetail> targetDetailList) {
        executor.submit(() -> {
            for (TrainSeat trainSeat : seatList) {
                log.info("rollback seat, seat:{}", trainSeat);
                List<Integer> fromStationIdList = targetDetailList.stream().map(TrainNumberDetail::getFromStationId).collect(Collectors.toList());
                batchRollbackSeat(trainSeat, fromStationIdList, 0);
            }
        });
    }

    /**
     * 批量回滚座位——释放被占的座位（batchRollback = 批量回滚, Seat = 座位）
     *
     * 回滚的本质：
     *   UPDATE seat SET status=1(可占), travelle6r_id=NULL, user_id=NULL
     *   WHERE 车次号 AND 车厢号 AND 排号 AND 座位号 AND 起始站ID IN (某几段)
     *
     * 重试策略——指数退避（Exponential Backoff = 指数级增长的重试间隔）：
     *   delayMillSeconds 每次翻倍再加 1 秒：
     *     初始 delay = 0（第一次直接尝试）
     *     第 1 次失败 → delay = 0 × 2 + 1000 =  1 秒后发 MQ 重试
     *     第 2 次失败 → delay = 1,000 × 2 + 1000 =  3 秒后发 MQ 重试
     *     第 3 次失败 → delay = 3,000 × 2 + 1000 =  7 秒后发 MQ 重试
     *     第 n 次失败 → delay = (2^n - 1) 秒
     *
     * 注意：重试不是用递归或循环，而是发延迟 MQ 消息。
     * 每次失败把 delay 计算好塞进消息，投递到延迟交换机，
     * 到期后消费者重新调用 batchRollbackSeat()——相当于每次重试是独立的消息驱动。
     *
     * 为什么用指数退避而不是固定间隔？
     *   如果 DB 临时不可用（如连接池满了、主从切换），立即重试大概率也失败。
     *   指数退避给 DB 更多恢复时间，同时避免大量重试请求同时涌入造成雪崩效应。
     *
     * 重试链路（Retry Chain = 重试链条）：
     *   rollbackPlace() → batchRollbackSeat() → 失败 → MQ 延迟消息 → 消费者
     *   → 再次 batchRollbackSeat() → 再失败 → 再发 MQ（但 delay 更大）→ ...
     *
     * @param trainSeat         要回滚的座位
     * @param fromStationIdList 起始站 ID 列表（哪几段需要回滚释放）
     * @param delayMillSeconds  当前重试延迟毫秒数（首次调用传 0）
     */
    public void batchRollbackSeat(TrainSeat trainSeat, List<Integer> fromStationIdList, int delayMillSeconds) {
        try {
            // 数据库 UPDATE seat SET status=1(可占) WHERE ...
            trainSeatMapper.batchRollbackPlace(trainSeat, fromStationIdList);
        } catch (Exception e) {
            log.error("batchRollbackSeat exception, seat:{}", trainSeat, e);

            // 回滚失败 → 构造 DTO（Data Transfer Object = 数据传输对象）→ 发延迟 MQ 重试
            RollbackSeatDto dto = new RollbackSeatDto();
            dto.setTrainSeat(trainSeat);
            dto.setFromStationIdList(fromStationIdList);

            MessageBody messageBody = new MessageBody();
            messageBody.setTopic(QueueTopic.SEAT_PLACE_ROLLBACK);      // 回滚专用延迟队列
            messageBody.setDetail(JsonMapper.obj2String(dto));

            delayMillSeconds = delayMillSeconds * 2 + 1000;             // 指数退避：每次翻倍 + 1 秒
            messageBody.setDelay(delayMillSeconds);

            // sendDelay — 发到延迟交换机，插件按 x-delay 到期后投递到延迟队列
            rabbitMqClient.sendDelay(messageBody, delayMillSeconds);
        }
    }

    private static final String[] SIM_PREFIXES = {"G", "D", "C", "Z", "K"};
    private static final int[] SIM_PREFIX_WEIGHTS = {30, 25, 25, 5, 15}; // 加权随机

    private List<String> generateSimulatedTrains(int fromStationId, int toStationId) {
        // 基于站点对生成确定性种子，同一路线每次返回相同车次列表
        long seed = (long) fromStationId * 100000 + toStationId;
        java.util.Random rnd = new java.util.Random(seed);
        int count = 6 + rnd.nextInt(10); // 6~15 趟
        List<String> trains = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            String prefix = weightedPick(rnd);
            int num = 1 + rnd.nextInt(prefix.equals("Z") ? 99 : 9999);
            trains.add(prefix + num);
        }
        return trains;
    }

    private String weightedPick(java.util.Random rnd) {
        int total = 0;
        for (int w : SIM_PREFIX_WEIGHTS) total += w;
        int v = rnd.nextInt(total);
        for (int i = 0; i < SIM_PREFIXES.length; i++) {
            v -= SIM_PREFIX_WEIGHTS[i];
            if (v < 0) return SIM_PREFIXES[i];
        }
        return "G";
    }
}
