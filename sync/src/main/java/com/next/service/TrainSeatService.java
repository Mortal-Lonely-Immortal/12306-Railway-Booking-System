package com.next.service;

import com.alibaba.otter.canal.protocol.CanalEntry;       // CanalEntry（Canal 数据实体）：封装 MySQL binlog 的行数据变更
import com.next.dao.TrainNumberMapper;                     // TrainNumberMapper：t_train_number 表 DAO
import com.next.model.TrainNumber;                         // TrainNumber：车次实体类
import com.next.model.TrainSeat;                           // TrainSeat：座位实体类（车厢号/排号/座位号/状态）
import lombok.extern.slf4j.Slf4j;                          // @Slf4j：Lombok，编译时注入 log 变量
import org.springframework.stereotype.Service;             // @Service：注册为 Spring Bean

import javax.annotation.Resource;                          // @Resource：JDK 标准注解，按名称注入 Bean
import java.util.List;

/**
 * 座位数据同步 Service（TrainSeat = 火车座位，Service = 业务服务层）
 *
 * <p><b>干什么的？</b><br>
 * Canal 监听到 MySQL t_train_seat 表有变更 → 调 handle() → 同步更新 Redis 里的座位状态和余票计数。
 * 这是 sync 模块联动 Redis 的关键——前台抢票时从 Redis 查余票和座位占用状态，
 * 如果 MySQL 变了 Redis 没跟着变，就会出现超卖（实际无座但 Redis 显示有票）。</p>
 */
@Service
@Slf4j
public class TrainSeatService {

    @Resource
    private TrainNumberMapper trainNumberMapper;               // 车次表 DAO，用于查车次号拼 Redis key

    @Resource
    private TrainCacheService trainCacheService;               // Redis 缓存服务（hset 标记座位状态，hincrBy 增减余票）

    /**
     * 处理 Canal 推送的 MySQL 座位表变更事件（handle = 处理）
     *
     * <p>流程：</p>
     * <ol>
     *   <li>只处理 UPDATE 事件（座位变更只有 UPDATE，没有 INSERT/DELETE）</li>
     *   <li>遍历变更列，提取座位各字段（id/车厢号/排号/座位号/车次ID/日期/起止站/状态）</li>
     *   <li>判断是否是 status 字段变了（只关心状态变更，其他字段变化不管）</li>
     *   <li>status=1（放票/空闲）→ 写两个 Redis 值：标记座位为 "0"（空闲）、余票数 +1</li>
     *   <li>status=2（占票/已售）→ 写两个 Redis 值：标记座位为 "1"（已占）、余票数 -1</li>
     * </ol>
     *
     * @param columns    Canal 推送的变更列（每列含列名、新值、是否被更新）
     * @param eventType  Canal 事件类型（INSERT/UPDATE/DELETE）
     */
    public void handle(List<CanalEntry.Column> columns, CanalEntry.EventType eventType) { // List 首字母大写（类名）
        if (eventType != CanalEntry.EventType.UPDATE) {       // 只处理 UPDATE 事件
            log.info("not update, no need care");
            return;                                            // return 在 if 的花括号里面，只在 UPDATE 时才跳出
        }

        // ==================== 第 1 步：解析变更列，组装 TrainSeat 对象 ====================
        TrainSeat trainSeat = new TrainSeat();                 // 空壳座位对象，逐个字段往里填值
        boolean isStatusUpdated = false;                       // 标记——本次变更是否改了 status 字段
        String money = null;                                   // 票价（Canal 传的字符串）
        String trainStart = null;                              // 发车时间（Canal 传的字符串）
        String trainEnd = null;                                // 到达时间（Canal 传的字符串）

        for (CanalEntry.Column column : columns) {             // 遍历 Canal 推送的每一个变更列
            if (column.getName().equals("status")) {           // 状态字段：1=空闲/放票，2=已占/已售
                trainSeat.setStatus(Integer.parseInt(column.getValue())); // String → int 填入座位对象
                if (column.getUpdated()) {                     // getUpdated() = 这个字段的值真的变了
                    isStatusUpdated = true;                    // status 变了，需要同步 Redis
                }
            } else if (column.getName().equals("id")) {         // 座位 ID（主键）
                trainSeat.setId(Long.parseLong(column.getValue())); // String → long
            } else if (column.getName().equals("carriage_number")) { // 车厢号（如 1~8 号车厢）
                trainSeat.setCarriageNumber(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("row_number")) { // 排号（如第 3 排）
                trainSeat.setRowNumber(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("seat_number")) { // 座位号（如 12 号座）
                trainSeat.setSeatNumber(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("train_number_id")) { // 车次 ID（对应 t_train_number 表的 id）
                trainSeat.setTrainNumberId(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("ticket")) {     // 车票日期（如 "2026-06-12"）
                trainSeat.setTicket(column.getValue());
            } else if (column.getName().equals("from_station_id")) { // 出发站 ID
                trainSeat.setFromStationId(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("to_station_id")) {   // 到达站 ID
                trainSeat.setToStationId(Integer.parseInt(column.getValue()));
            } else if (column.getName().equals("money")) {           // 票价（如 "553"）
                money = column.getValue();
            } else if (column.getName().equals("train_start")) {     // 发车时间（如 "2026-06-17 08:00:00"）
                trainStart = column.getValue();
            } else if (column.getName().equals("train_end")) {       // 到达时间（如 "2026-06-17 10:00:00"）
                trainEnd = column.getValue();
            }
        }

        if (!isStatusUpdated) {                               // status 没变 → 不关 Redis 的事，直接返回
            log.info("not status update, no need care");
            return;
        }
        log.info("update train seat: {}", trainSeat);

        // ==================== 第 2 步：查车次号 → 拼 Redis key ====================
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(trainSeat.getTrainNumberId()); // 查 MySQL 拿车次名
        if (trainNumber == null) {                             // 车次不存在（理论上不会，防御一下）
            log.error("trainNumber not found, id:{}", trainSeat.getTrainNumberId());
            return;
        }

        // Redis 的座位状态 Hash key = "车次名_日期"（如 "G1_20260612"）
        // 每个 field = "车厢_排_座位_出发站_到达站"（如 "1_3_12_北京_济南"）
        // value = "0" 空闲 或 "1" 已占
        String redisKey = trainNumber.getName() + "_" + trainSeat.getTicket(); // 例："G1_20260612"
        String redisField = trainSeat.getCarriageNumber() + "_"               // 例："1_3_12_北京_济南"
                + trainSeat.getRowNumber() + "_"
                + trainSeat.getSeatNumber() + "_"
                + trainSeat.getFromStationId() + "_"
                + trainSeat.getToStationId();

        if (trainSeat.getStatus() == 1) {                      // status=1 → 放票，座位变空闲
            trainCacheService.hset(redisKey, redisField, "0"); // 标记座位为 "0"（空闲/未被占），前端查票时会检查这个值
            trainCacheService.hincrBy(                         // 余票计数器 +1
                    redisKey + "_Count",                       // 例："G1_20260612_Count"
                    trainSeat.getFromStationId() + "_" + trainSeat.getToStationId(), // 例："1_2"（区间 ID）
                    1L                                        // +1（放票，多了一张可卖）
            );
            // 同时写座位详情到 _INFO Hash，供前端 grabTicket 查票价/时间，避免查 DB
            if (money != null && trainStart != null && trainEnd != null) {
                String infoField = trainSeat.getCarriageNumber() + "_"
                        + trainSeat.getRowNumber() + "_"
                        + trainSeat.getSeatNumber() + "_"
                        + trainSeat.getFromStationId();
                String infoValue = trainSeat.getId() + "|" + money + "|" + trainStart + "|" + trainEnd + "|" + trainSeat.getToStationId();
                trainCacheService.hset(redisKey + "_INFO", infoField, infoValue);
            }
            log.info("seat+1, trainNumber:{}, trainSeat:{}", trainNumber.getName(), trainSeat);
        } else if (trainSeat.getStatus() == 2) {               // status=2 → 占票，座位被卖出
            trainCacheService.hset(redisKey, redisField, "1"); // 标记座位为 "1"（已被占），其他请求看到就不抢这个座了
            trainCacheService.hincrBy(                         // 余票计数器 -1
                    redisKey + "_Count",
                    trainSeat.getFromStationId() + "_" + trainSeat.getToStationId(),
                    -1L                                       // -1（卖了一张，可售票少一张）
            );
            log.info("seat-1, trainNumber:{}, trainSeat:{}", trainNumber.getName(), trainSeat);
        } else {
            log.info("status updated not 1 or 2, no need care"); // 其他状态值无意义，不处理
        }
    }

}
