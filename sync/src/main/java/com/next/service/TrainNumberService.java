package com.next.service;

import com.alibaba.otter.canal.protocol.CanalEntry;       // CanalEntry（Canal 数据实体）：封装 MySQL binlog 的行数据
import com.google.common.base.Splitter;                    // Splitter（拆分器）：Guava 的字符串拆分工具，比 String.split 更灵活
import com.google.common.collect.Lists;                    // Lists（列表工具）：Guava 工厂方法，快速 new ArrayList
import com.google.common.collect.Maps;                     // Maps（Map 工具）：Guava 工厂方法，快速 new HashMap
import com.google.common.collect.Sets;                     // Sets（Set 工具）：Guava 工厂方法，快速 new HashSet
import com.next.common.TrainEsConstant;                   // TrainEsConstant（车次 ES 常量）：索引名/类型名/字段名的常量定义
import com.next.dao.TrainNumberDetailMapper;               // TrainNumberDetailMapper：t_train_number_detail 表 DAO
import com.next.dao.TrainNumberMapper;                     // TrainNumberMapper：t_train_number 表 DAO
import com.next.model.TrainNumber;                         // TrainNumber：车次实体类
import com.next.model.TrainNumberDetail;                   // TrainNumberDetail：车次详情（经停站）实体类
import com.next.util.JsonMapper;                           // JsonMapper：JSON 工具，对象 ↔ 字符串互转
import lombok.extern.slf4j.Slf4j;                          // @Slf4j：Lombok，编译时注入 log 变量
import org.elasticsearch.action.bulk.BulkRequest;          // BulkRequest：ES 批量请求，一次发多条 index/update/delete
import org.elasticsearch.action.bulk.BulkResponse;         // BulkResponse：ES 批量响应
import org.elasticsearch.action.get.GetResponse;           // GetResponse：ES 单条查询响应
import org.elasticsearch.action.get.MultiGetItemResponse;  // MultiGetItemResponse：批量查询中单条的结果
import org.elasticsearch.action.get.MultiGetRequest;       // MultiGetRequest：ES 批量按 ID 查询
import org.elasticsearch.action.get.MultiGetResponse;      // MultiGetResponse：ES 批量查询响应
import org.elasticsearch.action.index.IndexRequest;        // IndexRequest：ES 写入请求，相当于 INSERT
import org.elasticsearch.action.update.UpdateRequest;      // UpdateRequest：ES 更新请求，相当于 UPDATE SET
import org.springframework.stereotype.Service;             // @Service：注册为 Spring Bean
import org.springframework.util.CollectionUtils;           // CollectionUtils：Spring 的集合工具类，isEmpty 判空

import javax.annotation.Resource;                          // @Resource：JDK 标准注解，按名称注入 Bean
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 车次数据同步 Service（TrainNumber = 车次信息，Service = 业务服务层）
 *
 * <p><b>干什么的？</b><br>
 * Canal 监听到 MySQL t_train_number 表有变更 → 调 handle() 方法 → 同步更新 Redis 缓存和 ES 索引。
 * 这是 sync 模块最核心的方法——保证 Redis 和 ES 里的车次数据始终和 MySQL 保持一致。</p>
 */
@Service
@Slf4j
public class TrainNumberService {

    @Resource
    private TrainNumberMapper trainNumberMapper;               // 车次表 DAO（t_train_number）
    @Resource
    private TrainNumberDetailMapper trainNumberDetailMapper;   // 车次详情表 DAO（t_train_number_detail）
    @Resource
    private TrainCacheService trainCacheService;               // Redis 缓存服务（set/get/hset/hincrBy）
    @Resource
    private EsClient esClient;                                 // ES 客户端（index/update/get/bulk）

    /**
     * 处理 Canal 推送的 MySQL 变更事件（handle = 处理/应对）
     *
     * <p>流程：</p>
     * <ol>
     *   <li>只处理 UPDATE 事件（INSERT/DELETE 不管）</li>
     *   <li>从变更列中取出 id（主键）</li>
     *   <li>查 MySQL 获取最新的车次信息 + 经停站列表</li>
     *   <li>更新 Redis：把经停站列表序列化后缓存为 "TN_车次名"（如 "TN_G1"）</li>
     *   <li>更新 ES：刷新站间车次映射（如 北京_上海 → G1,D9,D386）</li>
     * </ol>
     *
     * @param columns    Canal 推送的变更列（每列含列名和新值）
     * @param eventType  Canal 事件类型（INSERT/UPDATE/DELETE）
     */
    public void handle(List<CanalEntry.Column> columns, CanalEntry.EventType eventType) throws Exception {
        if (eventType != CanalEntry.EventType.UPDATE) {       // 只关心 UPDATE，INSERT/DELETE 不管
            log.info("not update, no need care");
            return;
        }
        int trainNumberId = 0;
        for (CanalEntry.Column column : columns) {            // 遍历变更列，找 id 字段
            if (column.getName().equals("id")) {              // column.getName() = 字段名，"id" 是主键
                trainNumberId = Integer.parseInt(column.getValue()); // column.getValue() = 字段值，String → int
                break;                                       // 找到 id 就不用再遍历了
            }
        }
        TrainNumber trainNumber = trainNumberMapper.selectByPrimaryKey(trainNumberId); // 按主键查 MySQL 拿最新数据
        if (trainNumber == null) {                             // id 对应的车次不存在（可能是逻辑删除了）
            log.error("not found trainNumber, trainNumberId:{}", trainNumberId);
            return;
        }
        List<TrainNumberDetail> detailList = trainNumberDetailMapper.getByTrainNumberId(trainNumberId); // 查该车次的所有经停站
        if (CollectionUtils.isEmpty(detailList)) {             // 没有经停站数据，不处理
            log.warn("no detail, no need care, trainNumber:{}", trainNumber.getName());
            return;
        }
        trainCacheService.set(                                 // ① 更新 Redis：key = "TN_车次名"（TN = TrainNumber 前缀）
                "TN_" + trainNumber.getName(),                 //    例："TN_G1" → 存入该车次所有经停站的 JSON 数组
                JsonMapper.obj2String(detailList)              //    List<TrainNumberDetail> → JSON 字符串存 Redis
        );
        log.info("trainNumber:{} detailList update redis", trainNumber.getName());

        saveES(detailList, trainNumber);                       // ② 更新 ES：刷新站间车次映射
        log.info("trainNumber:{} detailList update es", trainNumber.getName());
    }

    /**
     * 同步 ES——更新站间车次映射（save = 保存/同步，ES = Elasticsearch）
     *
     * <p><b>核心逻辑：枚举车次的所有可能的出发站→到达站组合，然后把本车次名追加到对应的 ES 文档里。</b></p>
     *
     * <p>举例说明（D386 经停：北京→锦州→大连）：</p>
     * <pre>
     * detailList = [北京→锦州, 锦州→大连]
     * 可能组合：
     *   北京→锦州  （i=0,j=0：tmpFrom=北京, tmpTo=锦州）
     *   北京→大连  （i=0,j=1：tmpFrom=北京, tmpTo=大连）
     *   锦州→大连  （i=1,j=1：tmpFrom=锦州, tmpTo=大连）
     *
     * 对应 ES 文档：
     *   "北京_锦州" → train_number: "...,D386,..."
     *   "北京_大连" → train_number: "...,D386,..."
     *   "锦州_大连" → train_number: "...,D386,..."
     *
     * D387 也经停北京→大连：
     *   "北京_大连" → train_number: "...,D386,D387,..."
     * </pre>
     *
     * <p>用户搜北京→大连时，ES Get("北京_大连") → 直接拿到所有经过的车次号，不用实时算。</p>
     *
     * @param detailList   该车次的所有经停站（有序列表，按行驶顺序排列）
     * @param trainNumber  车次基本信息（车次号、起始站、终点站）
     */
    private void saveES(List<TrainNumberDetail> detailList, TrainNumber trainNumber) throws Exception {
        // ==================== 第 1 步：枚举所有出发站→到达站组合 ====================
        List<String> list = Lists.newArrayListWithExpectedSize(detailList.size() * detailList.size()); // 预分配容量，n² 最坏情况
        if (detailList.size() == 1) {                          // 只有 1 段 → 直接 isFromStation → toStation，不用组合
            int fromStationId = trainNumber.getFromStationId();
            int toStationId = trainNumber.getToStationId();
            list.add(fromStationId + "_" + toStationId);      // 例："1_3"（北京_大连）
        } else {                                               // 多段，detailList 按行驶顺序排列（有序的）
            for (int i = 0; i < detailList.size(); i++) {      // i = 出发段的下标
                int tmpFromStationId = detailList.get(i).getFromStationId(); // 从第 i 段出发
                for(int j = i; j < detailList.size(); j++) {   // j = 到达段的下标，j≥i（不能倒着走）
                    int tmpToStationId = detailList.get(j).getToStationId();  // 到第 j 段结束
                    list.add(tmpFromStationId + "_" + tmpToStationId);        // 记录组合，如 "北京_大连"
                }
            }
        }

        // ==================== 第 2 步：批量查 ES 现有数据 ====================
        MultiGetRequest multiGetRequest = new MultiGetRequest(); // 批量查询请求，一次查多个 doc ID
        for (String item : list) {                               // item = "fromId_toId"，如 "1_3"
            multiGetRequest.add(new MultiGetRequest.Item(        // 按 doc ID 查询，不走全文搜索
                    TrainEsConstant.INDEX,                       // 索引名："index-station-number"
                    TrainEsConstant.TYPE,                        // 类型名："doc"（ES 6.x 概念）
                    item                                         // doc ID："北京_大连"
            ));
        }
        MultiGetResponse multiGetResponse = esClient.multiGet(multiGetRequest); // 一次 HTTP 请求拿回所有文档

        // ==================== 第 3 步：逐条处理，生成 index 或 update 请求 ====================
        BulkRequest bulkRequest = new BulkRequest();             // 批量写请求，收集所有变更后一次发
        MultiGetItemResponse[] responses = multiGetResponse.getResponses(); // 结果与 list 下标一一对应

        for (int idx = 0; idx < responses.length; idx++) {       // 按下标遍历，方便拿回 doc ID
            MultiGetItemResponse itemResponse = responses[idx];
            String docId = list.get(idx);                        // 对应的 doc ID："fromStation_toStation"

            Map<String, Object> source = null;                   // ES 中已有的文档内容
            boolean exists = false;                              // 文档是否已在 ES 中存在

            if (itemResponse.isFailed()) {                       // 查失败了（最常见：索引不存在）
                log.warn("multiGet item failed, docId:{}, will treat as not exists", docId);
            } else {
                GetResponse getResponse = itemResponse.getResponse();
                if (getResponse != null && getResponse.isExists()) {
                    source = getResponse.getSourceAsMap();
                    exists = true;
                }
            }

            Map<String, Object> dataMap = Maps.newHashMap();
            if (!exists || source == null) {                     // 文档不存在（或索引不存在）→ 新建
                dataMap.put(TrainEsConstant.COLUMN_TRAIN_NUMBER, trainNumber.getName());
                bulkRequest.add(new IndexRequest(
                        TrainEsConstant.INDEX, TrainEsConstant.TYPE, docId
                ).source(dataMap));
            } else {                                             // 文档已存在 → 追加车次号（去重）
                String origin = (String) source.get(TrainEsConstant.COLUMN_TRAIN_NUMBER);
                Set<String> set = Sets.newHashSet(
                        Splitter.on(",").trimResults().omitEmptyStrings().split(origin));
                if (!set.contains(trainNumber.getName())) {
                    dataMap.put(TrainEsConstant.COLUMN_TRAIN_NUMBER,
                            origin + "," + trainNumber.getName());
                    bulkRequest.add(new UpdateRequest(
                            TrainEsConstant.INDEX, TrainEsConstant.TYPE, docId
                    ).doc(dataMap));
                }
            }
        }

        // ==================== 第 4 步：一次发完所有变更 ====================
        if (bulkRequest.numberOfActions() == 0) {                  // 无变更——ES 里已有所有站间组合
            return;
        }
        BulkResponse bulkResponse = esClient.bulk(bulkRequest);
        log.info("es bulk, response:{}", JsonMapper.obj2String(bulkResponse));
        if (bulkResponse.hasFailures()) {                         // 批量中任何一条失败（网络/分片问题）
            throw new RuntimeException("es bulk failure");        // 抛异常，让 Canal 重试推送
        }
    }
}
