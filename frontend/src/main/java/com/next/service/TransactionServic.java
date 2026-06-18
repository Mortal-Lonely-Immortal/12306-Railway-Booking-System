package com.next.service;

// Cache（缓存接口）：Google Guava 的本地缓存，类似 Map 但带过期时间
import com.google.common.cache.Cache;
// CacheBuilder（缓存构建器）：Builder 模式构建 Cache，设过期时间/最大容量
import com.google.common.cache.CacheBuilder;
// TrainStationMapper（车站 Mapper）：MyBatis 数据访问接口，操作 train_station 表
import com.next.dao.TrainStationMapper;
// TrainStation（车站 Model）：车站实体类，id/name/cityId 三个字段
import com.next.model.TrainStation;
// @Service（服务层注解）：声明为 Spring Bean，注册到 IoC 容器
import org.springframework.stereotype.Service;

// @Resource（资源注入注解）：JDK 标准注解，按名称注入 Bean
import javax.annotation.Resource;
// List（列表接口）：有序集合，getAll() 返回车站列表
import java.util.List;
// TimeUnit（时间单位枚举）：DAYS/HOURS/MINUTES/SECONDS，设缓存过期时间用
import java.util.concurrent.TimeUnit;

/**
 * 车站 Service（TrainStation = 车站，Service = 业务逻辑层）
 *
 * 干什么的？
 *   封装车站名称的查询逻辑。前端查余票时拿到的是车站 ID（fromStationId/toStationId），
 *   需要把 ID 翻译成中文名称（如 1→"北京南"）显示在页面上。
 *
 * 为什么用本地缓存？
 *   车站名称几乎不变（全国铁路车站就那么几千个），每次查票都去 MySQL 查一遍太浪费。
 *   用 Google Guava 的 Cache 做本地缓存，5 分钟过期——第一个请求查库并缓存，
 *   后续请求直接从内存拿，省掉几千次数据库查询。
 *
 * 和 TrainStationMapper 的关系：
 *   Mapper 只管"怎么查数据库"（SQL），Service 在 Mapper 外面包一层缓存策略——
 *   先看缓存有没有，没有再调 Mapper 查库，查到了塞回缓存。
 *   Controller 只调 Service，不知道背后是缓存还是查库——这是"单一职责"的体现。
 */
@Service                                                            // @Service：注册为 Spring 容器中的 Bean，Controller 通过 @Resource 注入
public class TransactionServic {

    /**
     * 车站本地缓存（static = 类级别共享，Cache = Guava 内存缓存）
     *
     * Key = stationId（Integer，如 1=北京南），Value = TrainStation 完整对象
     *
     * expireAfterWrite(5, TimeUnit.MINUTES)：
     *   写入后 5 分钟自动过期。过期不是立刻删，而是读的时候发现过期了再触发异步清除。
     *   设 5 分钟的原因：车站信息极少变动，设太长浪费内存（虽然就几千条），
     *   设太短缓存命中率低。5 分钟是中等折中。
     *
     * 为什么用 static？
     *   Spring 默认单例，Service 对象全局只有一个，所以 static 与否效果一样。
     *   但显式 static 表达意图：这个缓存是类级别共享的，和具体哪个 Service 实例无关。
     */
    private static Cache<Integer, TrainStation> stationCache = CacheBuilder.newBuilder()  // CacheBuilder：Builder 模式创建缓存
            .expireAfterWrite(5, TimeUnit.MINUTES) // 写入后 5 分钟过期
            .build();                               // build()：锁死配置，产出不可变 Cache 对象

    /**
     * 车站 Mapper（MyBatis 数据访问接口）
     *
     * @Resource 按名称（stationTrainMapper → trainStationMapper）注入 Bean。
     * 实际注入的是 MyBatis 动态代理生成的 Mapper 实现类，不是我们自己写的那几个方法——
     * 真正执行 SQL 的是 SqlSessionTemplate → SqlSessionFactory → DataSource → JDBC。
     */
    @Resource                                                       // @Resource：Spring 自动注入 Mapper 实例（IoC/DI）
    private TrainStationMapper trainStationMapper;                   // 车站 Mapper，操作 train_station 表

    /**
     * 查询所有车站（get = 获取，All = 全部）
     *
     * 直接调 Mapper 的 getAll()，不走缓存。为什么？
     *   getAll() 在后台管理页面用（展示车站列表），调用频率极低（管理员偶尔打开），
     *   没必要缓存。缓存只针对高频查询（getStationNameById），不要什么都缓存。
     */
    public List<TrainStation> getAll() {                             // List<TrainStation>：车站对象列表，Spring 序列化为 JSON 数组
        return trainStationMapper.getAll();                          // 调 Mapper → 执行 SQL "SELECT * FROM train_station"
    }

    /**
     * 根据车站 ID 查车站名（get = 获取，StationName = 车站名，ById = 按 ID）
     *
     * 这是本类的核心方法。前端查余票时，结果里只有 fromStationId=1, toStationId=2，
     * 需要把这两个数字翻译成"北京南"和"上海虹桥"显示给用户。
     * 整个查票流程会调这个方法几十次，所以必须加缓存。
     *
     * 逻辑（缓存穿透模式 Cache-Aside）：
     *   ① 先查缓存 → 命中了直接返回（最快，不查库）
     *   ② 缓存没命中 → 查数据库 → 查到了塞回缓存再返回
     *   ③ 数据库也没有 → 返回空串 ""（不抛异常，不影响主流程）
     *
     * 为什么命中没查到返回 "" 而不是 null？
     *   null 会导致前端显示 "null" 或 NPE，空串至少是友好降级。
     *
     * @param stationId  车站 ID（train_station.id，如 1=北京南）
     * @return           车站中文名（如 "北京南"），查不到则返回 ""
     */
    public String getStationNameById(int stationId) {                // int stationId：基本类型（不是 Integer），传进来不可能为 null
        TrainStation trainStation = stationCache.getIfPresent(stationId); // getIfPresent：查缓存，有则返回，无则返回 null（不触发加载）
        if (trainStation != null) {                                  // 缓存命中（!= 中间不能有空格）
            return trainStation.getName();                           // 直接返回车站名，不查库——这是最快路径
        }
        // 缓存未命中 → 查数据库
        trainStation = trainStationMapper.selectByPrimaryKey(stationId); // selectByPrimaryKey：按主键查，等价于 SELECT * WHERE id=?
        if (trainStation != null) {                                  // 数据库查到了
            stationCache.put(stationId, trainStation);               // 塞回缓存，下次再查同一个 stationId 就直接命中
            return trainStation.getName();                           // 返回车站名
        }
        return "";                                                   // 数据库也没有 → 返回空串，友好降级
    }

}
