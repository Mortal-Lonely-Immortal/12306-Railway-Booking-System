// package（包声明）：当前文件属于 com.next.service 包
package com.next.service;

// import（导入）：告诉编译器要用的外部类在哪里

// Lists（列表工具）：Guava 工具类，Lists.newArrayList() = new ArrayList<>() 的简写
import com.google.common.collect.Lists;
// Table（二维表接口）：Guava 提供的二维表，<行键, 列键, 值>，类似 Excel 表格
import com.google.common.collect.Table;
// PageQuery（分页查询参数）：封装 pageNo（页码）+ pageSize（每页条数），带 @Min 校验
import com.next.beans.PageQuery;
// TrainSeatLevel（座位等级枚举）：TOP_GRADE(0,特等座) / GRADE_1(1,一等座) / GRADE_2(2,二等座)
import com.next.common.TrainSeatLevel;
// TrainType（车型枚举）：CRH2(1220座) / CRH5(1244座)
import com.next.common.TrainType;
// TrainTypeSeatConstant（车型座位布局常量）：存每种车型的车厢/排/座位结构，生成座位时查表用
import com.next.common.TrainTypeSeatConstant;
// TrainNumberDetailMapper（车次详情 Mapper）：操作 train_number_detail 表
import com.next.dao.TrainNumberDetailMapper;
// TrainNumberMapper（车次 Mapper）：操作 train_number 表
import com.next.dao.TrainNumberMapper;
// BusinessException（业务异常）：自定义异常，业务规则不通过时抛
import com.next.exception.BusinessException;
// TrainNumber（车次 Model）：对应 train_number 表的一条记录
import com.next.model.TrainNumber;
// TrainNumberDetail（车次详情 Model）：对应 train_number_detail 表的一段行程
import com.next.model.TrainNumberDetail;
// TrainSeat（座位 Model）：对应 train_seat 表的一条记录（车票/座位信息）
import com.next.model.TrainSeat;
// TrainSeatMapper（座位表 Mapper）：seatDao 包下的数据访问接口，操作 train_seat 表（注意不是 dao 包的那个）
import com.next.seatDao.TrainSeatMapper;
// GenerateTicketParam（生成车票参数）：管理员点"生成车票"时传来的参数（车次ID + 发车日期）
import com.next.param.GenerateTicketParam;
import com.next.param.PublishTicketParam;
// TrainSeatSearchParam（座位搜索参数）：用户搜索座位时传来的条件
import com.next.param.TrainSeatSearchParam;
import com.next.util.StringUtil;
// BeanValidator（Bean 校验器）：扫描对象上的 @NotNull @Min 等注解并执行校验
import com.next.util.BeanValidator;
// SimpleEntry（简单键值对）：Java 标准库提供的一对值，这里用来存座位起止号范围
import java.util.AbstractMap.SimpleEntry;
// CollectionUtils（集合工具）：Apache Commons 提供，CollectionUtils.isEmpty(c) 判断集合是否为 null 或空
import org.apache.commons.collections.CollectionUtils;
// @Service（服务层注解）：Spring 注解，声明这是一个 Service Bean
import org.springframework.stereotype.Service;
// @Transactional（事务注解）：Spring 声明式事务，方法内抛异常自动回滚
import org.springframework.transaction.annotation.Transactional;

// @Resource（资源注入）：Java 标准依赖注入注解
import javax.annotation.Resource;
// LocalDateTime（本地日期时间）：Java 8 时间 API，不带时区的日期+时间（如 "2025-05-25 08:00"）
import java.time.LocalDateTime;
// ZoneId（时区ID）：如 ZoneId.systemDefault() 获取系统默认时区
import java.time.ZoneId;
// DateTimeFormatter（日期格式化器）：把字符串按格式转 LocalDateTime，或反过来
import java.time.format.DateTimeFormatter;
// Date（日期）：java.util.Date，旧版时间类，这里用于和数据库的 TIMESTAMP 字段对应
import java.util.Date;
// List（有序列表）：Java 集合框架
import java.util.List;
// Map（字典）：键值对集合，这里 <座位等级, 价格>
import java.util.Map;

/**
 * 座位 Service（TrainSeat = 火车座位 = 一张可售的车票）
 *
 * 座位是什么？
 *   train_seat 表存的是"这个车次的这个座位能不能卖"。
 *   每条记录 = 一趟车次 + 一个座位 + 该座位在哪段行程可用 + 是否已售出。
 *
 * 举例：G101 北京→上海，CRH2 车型有 1220 个座位。每段行程（北京→济南、济南→南京、
 * 南京→上海）都生成 1220 条 train_seat 记录，同车次不同行程段的座位共享同一套编号。
 *
 * 本 Service 负责：
 *   searchList()  → 多条件搜索座位列表（分页）
 *   count()       → 统计满足条件的座位总数
 *   countList()   → 多条件搜索全部匹配座位
 *   generate()    → 根据车次详情 + 车型布局，批量生成座位数据
 */
@Service
public class TrainSeatService {

    /** 座位 Mapper——seatDao 包下，操作 train_seat 表（含自定义的 searchList / count / countList / batchInsert） */
    @Resource
    private TrainSeatMapper trainSeatMapper;

    /** 车次 Mapper——操作 train_number 表，generate 时查车次信息 */
    @Resource
    private TrainNumberMapper trainNumberMapper;

    /** 车次详情 Mapper——操作 train_number_detail 表，generate 时遍历所有行程段 */
    @Resource
    private TrainNumberDetailMapper trainNumberDetailMapper;

    /** 事务 Service——批量插入时用到，事务控制保证一批数据原子性 */
    @Resource
    private TransactionService transactionService;

    // 注意：原来有个 @Resource TrainSeatService trainSeatService（自己注入自己），这是循环依赖，删掉了

    /**
     * 多条件搜索座位列表（分页）
     *
     * 方法签名逐词拆解：
     *   public                    → 谁都能调
     *   List<TrainSeat>           → 返回类型：装着 TrainSeat 对象的 List
     *   searchList                → 方法名
     *   (TrainSeatSearchParam param, PageQuery pageQuery) → 两个参数
     *     param      → 搜索条件（车次ID、车票编号、状态、车厢号、排号、座位号）
     *     pageQuery  → 分页参数（pageNo=第几页, pageSize=每页几条）
     *
     * @param param      搜索条件（各字段可选，传 null 的不参与筛选）
     * @param pageQuery  分页参数
     * @return           符合条件的座位列表（只返回当前页的数据）
     */
    public List<TrainSeat> searchList(TrainSeatSearchParam param, PageQuery pageQuery) {
        // BeanValidator.check()：执行参数对象上的校验注解（@NotNull @Min 等），不通过抛异常
        BeanValidator.check(param);
        BeanValidator.check(pageQuery);

        // selectByPrimaryKey（按主键查询）：根据 ID 查一条 train_number 记录
        // param.getTrainNumberId() → 前端传来的车次 ID
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(param.getTrainNumberId());
        // if 判断：trainNumber 为 null 说明数据库里没这个车次
        if (trainNumber == null) {
            // throw：抛异常，当前方法立即终止，异常消息"该车次不存在"最终返回给前端
            throw new BusinessException("该车次不存在");
        }

        // 调 Mapper 的 searchList 方法，传入各搜索条件 + 分页参数
        // trainNumber.getId() → 确认车次存在后，拿它的主键 ID 去查座位
        // pageQuery.getOffset() → 计算好的偏移量 = (pageNo - 1) * pageSize，如第1页→0，第2页→10
        // pageQuery.getPageSize() → 每页条数，如 10
        return trainSeatMapper.searchList(
            trainNumber.getId(),           // 车次 ID（必传）
            param.getTicket(),             // 车票编号（可选，null 时 SQL 自动跳过）
            param.getStatus(),             // 座位状态（可选）
            param.getCarriageNum(),        // 车厢号（可选）
            param.getRowNum(),             // 排号（可选）
            param.getSeatNum(),            // 座位号（可选）
            pageQuery.getOffset(),         // SQL LIMIT 的偏移量
            pageQuery.getPageSize()        // SQL LIMIT 的取几条
        );
    }

    /**
     * 统计满足搜索条件的座位总数（不分页）
     *
     * 用途：前端分页时需要知道"总共多少条"来算总页数。
     *
     * int 返回类型：基本类型 int，不是 Integer。这里不用包装类因为 count 不可能返回 null。
     *
     * @param param  搜索条件
     * @return       符合条件的座位总数
     */
    public int count(TrainSeatSearchParam param) {
        // BeanValidator.check(param)：校验搜索条件
        BeanValidator.check(param);

        // 查车次是否存在
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(param.getTrainNumberId());
        if (trainNumber == null) {
            throw new BusinessException("该车次不存在");
        }

        // 调 Mapper 的 count 方法，返回满足条件的座位总数
        return trainSeatMapper.count(
            trainNumber.getId(),
            param.getTicket(),
            param.getStatus(),
            param.getCarriageNum(),
            param.getRowNum(),
            param.getSeatNum()
        );
    }

    /**
     * 多条件搜索全部匹配的座位列表（不分页）
     *
     * 和 searchList 的区别：searchList 分页返回，countList 返回全部。
     *
     * @param param  搜索条件
     * @return       所有符合条件的座位列表
     */
    public List<TrainSeat> countList(TrainSeatSearchParam param) {
        BeanValidator.check(param);

        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(param.getTrainNumberId());
        if (trainNumber == null) {
            throw new BusinessException("该车次不存在");
        }

        return trainSeatMapper.countList(
            trainNumber.getId(),
            param.getTicket(),
            param.getStatus(),
            param.getCarriageNum(),
            param.getRowNum(),
            param.getSeatNum()
        );
    }

    /**
     * 发布票务（publish = 发布/上线）
     *
     * 发布是什么？
     *   generate() 已经把座位数据生成了，但前端还搜不到。发布就是把这些座位的
     *   状态从"待发布"（status=1）改成"可售"（status=0），用户才能搜到并购买。
     *
     * 流程：
     *   ① 校验参数
     *   ② 把前端传来的逗号分隔座位 ID 字符串切成 Long 列表
     *   ③ 遍历每个座位 ID → 查出来 → 改 status=0 → 更新入库
     *
     * @Transactional(rollbackFor = Exception.class)：
     *   事务注解——发布过程在一个数据库事务里，任意一个座位更新失败全部回滚。
     *
     * @param param PublishTicketParam（trainNumber=车次编号字符串, trainSeatIds=逗号分隔的座位ID列表）
     */
    /**
     * 发布票务（publish = 发布/上线，使座位对外可见）
     *
     * 状态机（Status State Machine = 状态流转规则）：
     *   0 → 未发布（generate 生成后的初始状态，用户端搜不到）
     *   1 → 已发布/可售（对外可见，可被购买）
     *   2 → 已售出/已占（被某个用户锁定）
     *
     * 调用链（Call Chain = 调用链路）：
     *   Admin 后台页面 → TrainSeatController.publish() → TrainSeatService.publish()
     *     → trainSeatMapper.batchPublish() → UPDATE train_seat SET status = 1
     *
     * @Transactional(rollbackFor = Exception.class)
     *   事务注解（Transaction Annotation = 声明式事务边界标记）
     *   rollbackFor = Exception.class → 任何异常（含检查型异常）都触发回滚，
     *   保证"部分座位发布成功、部分失败"的数据不一致不会发生
     *
     * @param param PublishTicketParam
     *              trainNumber  = 车次编号字符串（如 "C7855"），用于反查 trainNumberId
     *              trainSeatIds = 逗号分隔的座位 ID 列表（如 "1001,1002,1003"），
     *                             前端勾选哪些座位就传哪些
     */
    @Transactional(rollbackFor = Exception.class)
    public void publish(PublishTicketParam param) {
        // ① 参数校验（Bean Validation = Bean 字段约束校验）
        //   扫描 PublishTicketParam 上的 @NotBlank 等注解，不通过直接抛异常
        BeanValidator.check(param);

        // ② 把逗号分隔的 ID 字符串切成 Long 列表
        //    StringUtil.splitToListLong("1,2,3") → [1L, 2L, 3L]
        List<Long> seatIdList = StringUtil.splitToListLong(param.getTrainSeatIds());
        if (CollectionUtils.isEmpty(seatIdList)) {
            throw new BusinessException("未选中任何座位");
        }

        // ③ 根据车次名称（如 "C7855"）反查车次主键 ID
        //    因为 batchPublish 需要 trainNumberId 做分库分表路由键（Sharding Key）
        TrainNumber trainNumber = trainNumberMapper.findByName(param.getTrainNumber());
        if (trainNumber == null) {
            throw new BusinessException("车次不存在: " + param.getTrainNumber());
        }

        // ④ 批量发布：一条 UPDATE 把所有勾选座位从 0 改为 1
        //    SQL：UPDATE train_seat SET status = 1
        //         WHERE id IN (?,?,?) AND train_number_id = ? AND status = 0
        //    ret = 实际更新的行数（affected rows = 受影响行数）
        //    ret == 0 → 可能座位已发布过、ID 不存在、或状态不是 0（已被别人改了）
        int ret = trainSeatMapper.batchPublish(trainNumber.getId(), seatIdList);
        if (ret == 0) {
            throw new BusinessException("发布失败，请检查座位状态");
        }
    }

    /**
     * 批量生成座位（管理员录入车次行程后，点"生成车票"调用此方法）
     *
     * 流程：
     *   ① 校验参数
     *   ② 查车次是否存在
     *   ③ 查该车次的所有行程段（TrainNumberDetail 列表）
     *   ④ 根据车型查座位布局表（TrainTypeSeatConstant.getTable）
     *   ⑤ 遍历每段行程 → 每节车厢 → 每排 → 每个座位 → 建 TrainSeat 对象
     *   ⑥ 先删除旧数据（如果已生成过），再批量插入新座位
     *
     * @Transactional(rollbackFor = Exception.class)：
     *   事务注解——整个生成过程在一个数据库事务里，任意一步失败全部回滚。
     *   rollbackFor = Exception.class → 不只是 RuntimeException，任何异常都回滚。
     *
     * @param param  生成参数（trainNumberId=车次ID, fromTime=发车日期如"2025-05-25 08:00"）
     */
    @Transactional(rollbackFor = Exception.class)
    public void generate(GenerateTicketParam param) {
        // 第①步：校验参数
        BeanValidator.check(param);

        // 第②步：查车次——selectByPrimaryKey（按主键查一条）
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(param.getTrainNumberId());
        if (trainNumber == null) {
            throw new BusinessException("该车次不存在");
        }

        // 第③步：查车次详情——该车次的所有行程段（如北京→济南、济南→南京、南京→上海）
        // getByTrainNumberId：按车次 ID 查所有详情段，按 station_index 排序
        List<TrainNumberDetail> detailList = trainNumberDetailMapper.getByTrainNumberId(param.getTrainNumberId());
        // CollectionUtils.isEmpty()：Apache Commons 提供，判断集合是否为 null 或空
        //   detailList == null || detailList.isEmpty() 都返回 true
        if (CollectionUtils.isEmpty(detailList)) {
            throw new BusinessException("该车次无详情，需要先添加详情");
        }

        // 第④步：根据车型名（如 "CRH2"）查对应的枚举常量，再拿到座位布局表
        // TrainType.valueOf("CRH2")：枚举的静态方法 valueOf，根据字符串名找对应的枚举常量
        //   注意：valueOf 是 Java 编译器自动给每个枚举生成的，不需要手动写
        TrainType trainType = TrainType.fromDbValue(trainNumber.getTrainType());

        // TrainTypeSeatConstant.getTable(trainType)：静态方法，根据车型返回该车型的座位布局
        // 返回类型：Table<Integer, Integer, SimpleEntry<Integer, Integer>>
        //   行键 = 车厢号，列键 = 排号，值 = (座位起始号, 座位结束号) 的键值对
        //   如 seatTable.get(1, 3) → SimpleEntry(11, 15) → 第1车厢第3排，座位号 11~15
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> seatTable = TrainTypeSeatConstant.getTable(trainType);

        // 第⑤步：解析发车时间字符串 → LocalDateTime 对象
        // ZoneId.systemDefault()：获取服务器所在时区（中国默认 Asia/Shanghai）
        ZoneId zoneId = ZoneId.systemDefault();
        // DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")：定义日期格式模板
        //   yyyy=四位数年份 MM=两位数月份 dd=两位数日期 HH=24小时制小时 mm=分钟
        // LocalDateTime.parse(字符串, 格式)：把字符串按格式解析成 LocalDateTime 对象
        LocalDateTime fromLocalDateTime = LocalDateTime.parse(param.getFromTime(),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        // 车票编号（ticket）：取发车日期的紧凑格式，如 "20250525"
        // DateTimeFormatter.ofPattern("yyyyMMdd")：年月日紧凑格式
        // fromLocalDateTime.format(格式)：把 LocalDateTime 按格式转成字符串
        String ticket = fromLocalDateTime.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        // 装所有生成出来的 TrainSeat 对象，最后一批插入
        List<TrainSeat> seatList = Lists.newArrayList();

        // 累计分钟数：用来算每段行程的 fromDate（第一段 = 发车时间，后续段 = 上一段到达时间 + 等待时间）
        int accumulatedMinute = 0;

        // 第⑥步：遍历每段行程，为每段生成全部座位
        // for 循环语法：for (元素类型 变量名 : 集合) { ... } → 增强 for 循环，依次取集合的每个元素
        for (TrainNumberDetail detail : detailList) {
            // ===== 算这一段行程的发车时间和到达时间 =====

            // fromDate（本段的出发时间）= 发车时间 + 前面所有段的累计分钟数
            // accumulatedMinute 初始为 0，每轮循环累加
            // plusMinutes(n)：LocalDateTime 的方法，返回"加了 n 分钟后"的新 LocalDateTime（不修改原对象）
            // atZone(zoneId)：给 LocalDateTime 附上时区，变成 ZonedDateTime
            // toInstant()：把 ZonedDateTime 转成时间戳 Instant
            // Date.from(instant)：把 Instant 转成 java.util.Date（数据库的 TIMESTAMP 类型对应 Date）
            Date fromDate = Date.from(
                fromLocalDateTime.plusMinutes(accumulatedMinute).atZone(zoneId).toInstant()
            );

            // toDate（本段的到达时间）= 发车时间 + 本段的 relativeMinute
            // detail.getRelativeMinute()：此行段从发车到该站的分钟数（相对于发车时间，不是相对于上一站）
            Date toDate = Date.from(
                fromLocalDateTime.plusMinutes(detail.getRelativeMinute()).atZone(zoneId).toInstant()
            );

            // splitSeatMoney（自定义方法）：把票价字符串按 "/" 分割，转成 <座位等级, 价格> 的 Map
            //   如 detail.getMoney() = "553.0" → Map {0=553, 1=553, 2=553}
            //   如 detail.getMoney() = "880/660/553" → Map {0=880, 1=660, 2=553}
            Map<Integer, Integer> seatMoneyMap = splitSeatMoney(detail.getMoney());

            // ===== 遍历座位布局表的每个格子（车厢+排 → 座位起止号） =====
            // seatTable.cellSet()：Guava Table 的方法，返回所有有值的格子（Set<Cell>）
            // Table.Cell 是 Table 内部接口，有 getRowKey()（行键=车厢号）、getColumnKey()（列键=排号）、getValue()（值=座位起止号）
            for (Table.Cell<Integer, Integer, SimpleEntry<Integer, Integer>> cell : seatTable.cellSet()) {
                Integer carriage = cell.getRowKey();    // 车厢号，如 1、2、3...
                Integer row = cell.getColumnKey();      // 排号，如 1、2、3...

                // getSeatLevel：根据车型+车厢号查该车厢的座位等级（特等座/一等座/二等座）
                TrainSeatLevel seatLevel = TrainTypeSeatConstant.getSeatLevel(trainType, carriage);

                // 根据座位等级从 seatMoneyMap 取对应的价格
                // seatLevel.getLevel() → 0=特等座 1=一等座 2=二等座
                // Auto-unboxing：Integer → int，Map.get() 返回 Integer，赋值给 int 时自动拆箱
                int money = seatMoneyMap.get(seatLevel.getLevel());

                // cell.getValue() → SimpleEntry<起始座位号, 结束座位号>
                //   如 SimpleEntry(1, 5) → 这排的座位号从 1 到 5（5 个座）
                SimpleEntry<Integer, Integer> rowSeatRange = cell.getValue();

                // ===== 遍历这一排的每个座位号 =====
                // for 循环：int seat = 起始号; seat <= 结束号; seat++
                //   seat 是循环变量（每次循环自动+1），从 rowSeatRange.getKey()（起始号）一直到 getValue()（结束号）
                for (int seat = rowSeatRange.getKey(); seat <= rowSeatRange.getValue(); seat++) {

                    // Builder 模式构建 TrainSeat 对象
                    // TrainSeat.builder()：@Builder 生成，返回 TrainSeatBuilder
                    TrainSeat trainSeat = TrainSeat.builder()
                        .carriageNumber(carriage)                                          // 车厢号
                        .rowNumber(row)                                                    // 排号
                        .seatNumber(seat)                                                  // 座位号（本排内的编号）
                        .seatLevel(seatLevel.getLevel())                                   // 座位等级编号（0/1/2）
                        .trainStart(fromDate)                                              // 本段行程的发车时间
                        .trainEnd(toDate)                                                   // 本段行程的到达时间
                        .trainNumberId(trainNumber.getId())                                // 所属车次 ID
                        .showNumber(carriage + "车" + row + "排" + seat + "座")              // 展示用字符串（如 "1车3排5座"）
                        .ticket(ticket)                                                    // 车票编号（日期紧凑格式）
                        .money(money)                                                      // 票价（单位：元）
                        .status(0)                                                         // 座位状态：0=未发布
                        .fromStationId(detail.getFromStationId())                          // 本段的出发站 ID
                        .toStationId(detail.getToStationId())                              // 本段的到达站 ID
                        .userId(0L)                                                        // 未售出，填 0
                        .travellerId(0L)                                                   // 未售出，填 0
                        .build();                                                          // build()：组装完成，产出 TrainSeat

                    // seatList.add(trainSeat)：把建好的座位对象加入列表
                    seatList.add(trainSeat);
                }   // 座位号循环结束
            }   // 车厢/排遍历结束

            // 累加本段的时间：relativeMinute（到达耗时）+ waitMinute（在本站等待时间）
            // 下一段的 fromDate 就从累加后的分钟数开始
            accumulatedMinute += detail.getRelativeMinute() + detail.getWaitMinute();

        }   // 行程段遍历结束

        // TODO：这里应该先删掉旧数据再插入，防止重复生成。后续加上：
        //   trainSeatMapper.deleteByTrainNumberId(trainNumber.getId());

        // 第⑦步：批量插入所有生成的座位——调 TransactionService.batchInsert()，内部自动分片+并行插入
        transactionService.batchInsert(seatList);
    }

    /**
     * 把票价字符串按 "/" 分割，转成 <座位等级编号, 价格> 的 Map
     *
     * 票价字符串的两种格式：
     *   单一价格： "553.0"        → 所有等级同价       → Map {0=553, 1=553, 2=553}
     *   分级价格： "880/660/553"  → 特等/一等/二等 不同价 → Map {0=880, 1=660, 2=553}
     *
     * 语法拆解：
     *   private                 → 访问修饰符：只有本类内部能用
     *   Map<Integer, Integer>   → 返回类型：<座位等级编号, 金额> 的 Map（泛型指定键和值都是 Integer）
     *   splitSeatMoney          → 方法名（驼峰命名）
     *   (String moneyStr)       → 参数：票价字符串，变量名 moneyStr
     *
     * @param moneyStr  数据库里的票价字符串，如 "553.0" 或 "880/660/553"
     * @return          <座位等级, 价格分> 的 Map，价格单位是分（避免浮点精度问题）
     */
    private Map<Integer, Integer> splitSeatMoney(String moneyStr) {
        // String.split("/")：把字符串按 "/" 切割成数组
        //   如 "880/660/553".split("/") → ["880", "660", "553"]
        String[] parts = moneyStr.split("/");

        // new java.util.HashMap<>()：用具体的 HashMap 类，避免和 Guava Maps 混淆
        // 抽象类 Map 不能用 new，需要具体实现类 HashMap
        Map<Integer, Integer> result = new java.util.HashMap<>();

        if (parts.length == 1) {
            // 只有一段：所有等级同价
            // Integer.parseInt(parts[0])：把字符串 "553" 转成 int 553
            //   注意：parts[0] 是 "553.0"，parseInt 遇到小数点会抛异常，所以先切掉小数部分
            //   parts[0].indexOf('.')：找小数点的位置，如 "553.0" → 返回 3
            //   parts[0].substring(0, dotIndex)：截取小数点之前的部分，如 "553.0" → "553"
            String price = parts[0];
            if (price == null || price.trim().isEmpty()) {
                result.put(0, 0); result.put(1, 0); result.put(2, 0);
                return result;
            }
            int dotIndex = price.indexOf('.');
            if (dotIndex > 0) {
                price = price.substring(0, dotIndex);
            }
            int money = Integer.parseInt(price);
            result.put(0, money);    // 特等座
            result.put(1, money);    // 一等座
            result.put(2, money);    // 二等座
        } else {
            // ========== 多段价格：按顺序对应 特等/一等/二等 ==========
            // 如 "880/660/553" → parts = ["880", "660", "553"]
            //   parts[0]="880" 对应特等座(等级0)、parts[1]="660" 对应一等座(等级1)、parts[2]="553" 对应二等座(等级2)

            // for 循环拆解：
            //   int i = 0               → 循环变量 i，初始值 0（从数组第一个元素开始）
            //   i < parts.length        → 循环条件：i 小于数组长度时继续（不越界）
            //   &&                      → 逻辑"与"：两边都为 true 才继续；左边 false 则右边不计算（短路）
            //   i < 3                   → 只要 3 个等级（0=特等 1=一等 2=二等），超出 3 的忽略
            //   i++                     → 每次循环结束 i 自增 1（等价于 i = i + 1）
            for (int i = 0; i < parts.length && i < 3; i++) {

                // parts[i]：取数组的第 i 个元素（下标从 0 开始）
                //   i=0 → parts[0] = "880"（特等座价格）
                //   i=1 → parts[1] = "660"（一等座价格）
                //   i=2 → parts[2] = "553"（二等座价格）
                String price = parts[i];
                if (price == null || price.trim().isEmpty()) {
                    result.put(i, 0);
                    continue;
                }
                int dotIndex = price.indexOf('.');

                // dotIndex > 0：判断小数点存在且前面有数字
                //   -1 > 0 → false（没小数点，跳过截取，直接 parseInt）
                //    0 > 0 → false（小数点在最前面，如 ".0"，跳过防止截出空串报错）
                //    3 > 0 → true（小数点前面有数字，截掉小数部分）
                if (dotIndex > 0) {
                    // price.substring(0, dotIndex)：截取 [0, dotIndex) 即从开头到小数点之前
                    //   "553.0".substring(0, 3) → "553"（3 是左闭右开，取索引 0,1,2，不含 3）
                    price = price.substring(0, dotIndex);
                }

                // Integer.parseInt(price)：静态方法，把字符串转成 int 基本类型
                //   Integer.parseInt("880") → int 880
                // result.put(i, money)：把键值对放入 Map
                //   i 是座位等级编号（0/1/2），money 是对应的价格
                //   如 result.put(0, 880) → Map {0=880}
                result.put(i, Integer.parseInt(price));
            }
        }
        return result;
    }

}
