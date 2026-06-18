package com.next.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.next.dao.TrainStationMapper;
import com.next.model.TrainStation;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 车站 Service（TrainStation = 火车站, Service = 业务服务层）
 *
 * 职责：车站信息查询 + Guava 本地缓存（Local Cache = JVM 进程内缓存）
 *
 * 为什么车站数据用本地缓存而不是 Redis？
 *   车站信息是典型的"读多写少、数据量小、基本不变"的数据——
 *   全国高铁站不到 2000 个，一个 Station 对象几百字节，全量缓存也才几百 KB。
 *   本地缓存（Guava Cache）直接内存取，比 Redis 网络 IO 快 100 倍以上（微秒级 vs 毫秒级）。
 *   车站名几乎不改，5 分钟过期足够，即使 Redis 挂了也不影响查车站。
 *
 * 和 TrainCacheService（Redis 缓存）的关系：
 *   TrainStationService → Guava 本地缓存（JVM 内，微秒级），存车站信息
 *   TrainCacheService   → Redis 远程缓存（网络 IO，毫秒级），存余票/车次
 *   两级缓存互补：Guava 挡 99% 车站查询，Redis 挡 99% 余票查询
 *
 * 详细对比见 [[cache-interview-reference]]（Guava vs Redis 选型）。
 */
@Service
public class TrainStationService {

    /**
     * Guava Cache——车站本地缓存（stationCache = 车站缓存）
     *
     * CacheBuilder.newBuilder()         — Builder 模式创建缓存实例
     * .expireAfterWrite(5, MINUTES)     — 写入后 5 分钟自动过期（expireAfterWrite = 写后过期）
     *                                     每次插入/更新都重置这个 key 的过期倒计时
     * .build()                          — 构建最终的 Cache 对象（不可变）
     *
     * 为什么用 expireAfterWrite 而不是 expireAfterAccess（访问后过期）？
     *   车站数据不常变，expireAfterWrite 保证最多 5 分钟就能拿到最新数据；
     *   如果用 expireAfterAccess，频繁访问的 key 永远不过期，数据更新永远不生效。
     *
     * static（静态）的含义：
     *   这个缓存属于类本身，不属于任何一个实例。不管 Spring 创建了多少个
     *   TrainStationService Bean，都共享同一个 stationCache。
     *   类比：教室里的空调是 static——全班同学共享；每个人的保温杯不是 static——各用各的。
     *
     * Cache<Integer, TrainStation> 泛型：
     *   key = Integer（stationId，车站 ID）
     *   value = TrainStation（车站对象，含名称/拼音/所属城市等）
     */
    private static Cache<Integer, TrainStation> stationCache = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES).build();

    @Resource
    private TrainStationMapper trainStationMapper;  // 车站表 Mapper

    /**
     * 获取全部车站列表
     *
     * @return 所有车站的 List（不带缓存，每次直接查库）
     */
    public List<TrainStation> getAll() {
        return trainStationMapper.getAll();
    }

    /**
     * 根据车站 ID 查车站名称——带 Guava 本地缓存（Cache-Aside 模式）
     *
     * 流程（Cache-Aside = 旁路缓存，应用程序自己管缓存的读写）：
     *   ① getIfPresent(id) — 查缓存
     *   ② 命中 → 直接返回车站名
     *   ③ 未命中 → 查数据库（selectByPrimaryKey = 按主键查询）
     *   ④ 查到了 → 写入缓存 → 返回车站名
     *   ⑤ 没查到 → 返回空字符串（静默降级，不抛异常）
     *
     * 为什么车站名要缓存？
     *   余票列表里每个车次都要显示起止站名，一次查票可能调用几十次这个方法。
     *   没有缓存的话，每次查票 = 几十次 SELECT，数据库撑不住。
     *   Guava 缓存命中后微秒级返回，数据库基本无压力。
     *
     * getIfPresent vs get 的区别（Guava Cache 的方法选择）：
     *   getIfPresent(key)  — 缓存有就返回，没有就返回 null，不自动加载
     *   get(key, loader)   — 缓存有就返回，没有就调 loader 加载并缓存（自动回源）
     *   本方法选择手动回源（不用 loader），因为回源逻辑简单，手动控制更灵活
     *
     * @param stationId  车站 ID（主键）
     * @return           车站名称（如"北京南"），查不到返回 ""
     */
    public String getStationNameById(int stationId) {
        // 第一步：查 Guava 本地缓存
        TrainStation trainStation = stationCache.getIfPresent(stationId);  // getIfPresent = 有就返回，没有返回 null
        if (trainStation != null) {
            return trainStation.getName();  // 缓存命中 → 直接返回，不查数据库
        }

        // 第二步：缓存未命中 → 查数据库（selectByPrimaryKey = 按 ID 查）
        trainStation = trainStationMapper.selectByPrimaryKey(stationId);
        if (trainStation != null) {
            // 查到 → 写入缓存 → 返回名称
            stationCache.put(stationId, trainStation);  // put = 把数据塞进缓存
            return trainStation.getName();
        }

        // 第三步：数据库也没有 → 返回空串（不抛异常，上层用空串展示"未知车站"）
        return "";
    }
}
