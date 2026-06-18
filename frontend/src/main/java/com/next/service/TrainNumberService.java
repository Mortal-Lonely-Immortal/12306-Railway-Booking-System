package com.next.service;

// Cache（缓存接口）：Google Guava 本地内存缓存，key-value 结构，带自动过期
import com.google.common.cache.Cache;
// CacheBuilder（缓存构建器）：Builder 模式构建 Cache，设过期时间/最大容量
import com.google.common.cache.CacheBuilder;
// TrainNumberMapper（车次 Mapper）：MyBatis 数据访问接口，操作 train_number 表
import com.next.dao.TrainNumberMapper;
// TrainNumber（车次 Model）：车次实体，含 name（车次编号）/ fromStationId / toStationId 等
import com.next.model.TrainNumber;
// @Service（服务层注解）：声明为 Spring Bean
import org.springframework.stereotype.Service;

// @Resource（资源注入）：JDK 标准注解，按名称注入 Bean
import javax.annotation.Resource;
// TimeUnit（时间单位枚举）：设缓存过期时间用（MINUTES/HOURS/DAYS）
import java.util.concurrent.TimeUnit;
import java.util.List;

/**
 * 车次 Service（TrainNumber = 车次编号如 G1/D311/K1805，Service = 业务逻辑层）
 *
 * 干什么的？
 *   封装车次信息的查询逻辑。前端查余票时拿到的是 trainNumberId，
 *   需要反查出车次全名（如 "G1"）或根据车次名查车次对象。
 *   TrainSeatService.searchLeftCount 会调本类的 findByNameFromCache。
 *
 * 为什么用缓存？
 *   车次信息（如 G1 从北京南→上海虹桥）是固定时刻表，极少变动。
 *   一次查票请求可能调几十次（每个车次都要查），全部直接查库浪费连接池资源。
 *   用 Guava Cache 本地缓存，5 分钟过期——第一个请求查库并缓存，
 *   后续请求直接从内存拿（微秒级 vs 数据库毫秒级，快 1000 倍以上）。
 *
 * Guava Cache 内部原理（和 HashMap 的区别）：
 *   HashMap：put 进去永不删除，内存只增不减 → 可能 OOM（内存溢出）
 *   Guava Cache：put 进去后，到期自动淘汰 + 有过期策略（expireAfterWrite / expireAfterAccess）
 *   底层是 ConcurrentHashMap（分段锁保证并发安全） + 后台清理线程（定期扫过期条目）
 *   expireAfterWrite（写入后过期）= 从 put 那一刻开始计时，5 分钟后自动删除
 *   expireAfterAccess（访问后过期）= 每次 get 都重置计时器，5 分钟没人访问才删除
 *   这里用 expireAfterWrite 是因为车次时刻表是静态数据，不依赖访问频率
 *
 * 为什么 cache 用 static？
 *   static = 类级别共享，不是实例级别。Spring 默认单例（Singleton = 全容器只有一个实例），
 *   不加 static 也能工作（只有一个实例一个 cache）。
 *   加 static 是防万一——即使以后有人改成多例（Prototype），Cache 也只有一个，不会重复。
 *
 * 和 TrainStationService 的区别：
 *   TrainStationService 缓存的是 "车站名"（String），key 是 Integer stationId。
 *   本类缓存的是整个 TrainNumber 对象（含 fromStationId/toStationId/seatNum 等），
 *   key 是 String name（车次编号如 "G1"）——因为业务代码通常先知道车次名。
 *
 * 和 TrainNumberMapper 的关系：
 *   Mapper 只管"怎么查数据库"（SQL），本类在 Mapper 外面包一层缓存策略。
 *   和 TrainStationService 一样用的是 Cache-Aside 模式——先查缓存，没有再查库。
 */
@Service                                                            // @Service：注册为 Spring 业务层 Bean
public class TrainNumberService {

    /**
     * 车次本地缓存（static = 类级别共享，只此一份；Cache = Guava 内存缓存）
     *
     * Key   = String 车次名（如 "G1"、"D311"），不是数字 ID——业务代码通常先知道车次名
     * Value = TrainNumber 完整对象（含 fromStationId / toStationId / trainType / seatNum 等所有字段）
     *
     * expireAfterWrite(5, TimeUnit.MINUTES)：
     *   写入后 5 分钟过期。和 stationCache 一样设 5 分钟——车次时刻表极少变，
     *   设太长没意义（全表就几千条，内存装得下），设太短缓存命中率低。
     *
     * Guava Cache 和 HashMap 的本质区别：
     *   HashMap：put("G1", obj) 后永远在内存里，除非手动 remove → 可能 OOM
     *   Cache：put 进去后由 Guava 管理生命周期，到期自动淘汰（Eviction = 驱逐）
     *   淘汰策略：expireAfterWrite（写入后计时）/ expireAfterAccess（最后访问后计时）
     *             / maximumSize（条目数上限）/ weakKeys（弱引用 Key）
     *   这里只用 expireAfterWrite——时刻表是静态数据，和访问频率无关
     *
     * 为什么不用 Redis 缓存？
     *   车次全表 ~2000 条，每条 ~200 字节 → 总共不到 400KB，本地内存完全装得下。
     *   本地缓存的访问延迟是微秒级（内存），Redis 是亚毫秒级（网络 IO + 序列化）。
     *   对于查询频次极高的车次查询来说，本地缓存比 Redis 快 100~1000 倍。
     *   但 Redis 缓存适用于"数据量大到本地装不下"或"多机共享"的场景。
     */
    private static Cache<String, TrainNumber> trainNumberCache = CacheBuilder.newBuilder()  // CacheBuilder：Builder 模式
            .expireAfterWrite(5, TimeUnit.MINUTES) // 写入后 5 分钟过期
            .build();                               // build()：锁死配置，产出不可变 Cache

    /**
     * 车次 Mapper（MyBatis 数据访问接口）
     *
     * @Resource 注入 trainNumberMapper Bean。
     * 实际注入的是 MyBatis 动态代理生成的实现类，底层调用链：
     *   Mapper 代理 → SqlSessionTemplate → SqlSessionFactory → DataSource → JDBC → MySQL
     */
    @Resource                                                       // @Resource：Spring 自动注入 Mapper 实例
    private TrainNumberMapper trainNumberMapper;                     // 车次 Mapper，操作 train_number 表

    /**
     * 按车次名查车次（带缓存）— find = 查找，ByName = 按名称，FromCache = 先从缓存取
     *
     * 这是本类唯一的公开方法。TrainSeatService.searchLeftCount 在 parallelStream 里
     * 并行调它——每个车次都要查出 TrainNumber 对象取得 trainType 和 fromStationId。
     *
     * 逻辑（Cache-Aside 模式 = 旁路缓存模式）：
     *   ① getIfPresent(name) —— 先查缓存（getIfPresent = 只查缓存，不触发自动加载）
     *      → 命中：直接返回（内存访问，微秒级，不经过网络/磁盘）
     *      → 未命中：继续往下
     *   ② trainNumberMapper.findByName(name) —— 查数据库
     *      MyBatis 代理 → SqlSession → JDBC → MySQL → 执行 SQL：
     *      SELECT * FROM train_number WHERE name = ?
     *      → 查到了：把结果塞回缓存（cache.put），下次就命中了
     *      → 没查到：返回 null
     *
     * Cache-Aside 这个名字来自：业务代码"站在缓存旁边"，自己决定"读缓存还是读库"，
     * 缓存框架不参与这个决策（不像 Cache-Through 模式那样缓存自动加载）。
     *
     * 为什么不用 Guava Cache 的自动加载（CacheLoader）？
     *   CacheLoader 要求提供一个统一的加载函数，get 时缓存未命中自动调用。
     *   但这里加载逻辑太简单（就一行 Mapper 调用），用 CacheLoader 反而多一层抽象。
     *   而且 CacheLoader 抛异常时会被包装成 UncheckedExecutionException，不方便处理。
     *
     * 线程安全分析：
     *   Guava Cache 底层是 ConcurrentHashMap，多线程并发 get/put 是安全的。
     *   极端情况：两个线程同时查 "G1" 都没命中，同时调 Mapper 查库——
     *   最后各 put 一次，后 put 的覆盖前面的，结果一样（都是同一个 TrainNumber），没问题。
     *
     * @param name  车次编号字符串（如 "G1"、"D311"、"K1805"）
     * @return      TrainNumber 完整对象（含 fromStationId / toStationId / trainType 等），
     *              查不到返回 null（让调用方自己决定是抛异常还是跳过）
     */
    public TrainNumber findByNameFromCache(String name) {            // String name：车次编号，不是数字 ID
        TrainNumber trainNumber = trainNumberCache.getIfPresent(name); // getIfPresent：仅查询缓存，不触发自动加载
        if (trainNumber != null) {                                   // 缓存命中（最快路径，微秒级）
            return trainNumber;                                      // 直接返回，不走数据库
        }
        // 缓存未命中 → 查数据库（毫秒级，比缓存慢 1000+ 倍）
        trainNumber = trainNumberMapper.findByName(name);            // 调 MyBatis 代理 → JDBC → SQL：SELECT ... WHERE name = ?
        if (trainNumber != null) {                                   // 数据库查到了
            trainNumberCache.put(name, trainNumber);                   // 塞回缓存，下次同一个 name 直接命中
        }
        return trainNumber;                                          // 查到了返回对象，查不到返回 null
    }

    public List<String> findNamesByStationPair(Integer fromStationId, Integer toStationId) {
        return trainNumberMapper.findNamesByStationPair(fromStationId, toStationId);
    }

}
