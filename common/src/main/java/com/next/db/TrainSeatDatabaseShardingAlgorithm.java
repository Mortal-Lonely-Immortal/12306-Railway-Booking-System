package com.next.db;

// PreciseShardingAlgorithm：精确分片算法接口，实现它来定义自己的分库/分表规则
import io.shardingsphere.api.algorithm.sharding.standard.PreciseShardingAlgorithm;
// PreciseShardingValue：封装了分片键的值（如 train_number_id=1007），算法从中取值来计算路由
import io.shardingsphere.api.algorithm.sharding.PreciseShardingValue;

import java.util.Collection;  // Java 集合框架的接口（List、Set 等的父接口）

/**
 * 座位库分库算法
 *
 * 什么是接口（interface）？
 *   接口是一份"合同"，定义了某类必须具备哪些方法，但不写具体实现。
 *   比如 PreciseShardingAlgorithm 只声明了 doSharding() 方法，不写逻辑。
 *   你的类 implements 它，就必须 @Override 并写出具体逻辑。
 *   好处：框架只依赖接口，不关心实现——你换分库算法只需新建一个类，框架不用改。
 *
 * 作用：根据 train_number_id 的值，决定数据存到 5 个库中的哪一个
 *
 * 路由规则：train_number_id % 5 → 余数 1→DB1, 2→DB2, 3→DB3, 4→DB4, 0→DB5（余 0 算作 5）
 *   例：train_number_id = 1007 → 1007 % 5 = 2 → 路由到 trainSeatDB2
 *   例：train_number_id = 1015 → 1015 % 5 = 0 → 路由到 trainSeatDB5
 *
 * implements PreciseShardingAlgorithm<Integer>
 *   PreciseShardingAlgorithm 是 Sharding-JDBC 提供的"精确分片"接口（等号匹配，不是范围匹配）
 *   <Integer> 表示分片键的类型（train_number_id 是整数）
 */
public class TrainSeatDatabaseShardingAlgorithm implements PreciseShardingAlgorithm<Integer> {

    /** 库名前缀，拼接后得 trainSeatDB1、trainSeatDB2 ... trainSeatDB5 */
    private final static String PREFIX = "trainSeatDB";

    /**
     * 核心计算：把分片键的值算成对应的库编号（1~5）
     *
     * @param val  分片键的值，即 train_number_id（如 1007）
     * @return     完整库名，如 "trainSeatDB2"
     *
     * 算法：val % 5，余数 0 → 编号 5，其余 → 编号 1~4
     *   为什么要 0→5 而不是 0→0？因为库名是 trainSeatDB1~trainSeatDB5，没有 trainSeatDB0
     */
    private String determineDB(int val) {
        int db = val % 5;      // 取模，结果 0~4
        if (db == 0) {
            db = 5;            // 余数 0 → 编号 5
        }
        return PREFIX + db;    // "trainSeatDB" + 编号 → "trainSeatDB2"
    }

    /**
     * 分片算法入口（Sharding-JDBC 框架自动调用）
     *
     * @param availableTargetNames  所有可用的数据源名称（就是配置里那 5 个库名）
     * @param shardingValue         封装了分片键的值（train_number_id）
     * @return                      最终路由到的库名（如 "trainSeatDB3"）
     *
     * 调用链路：
     *   插入 SQL: INSERT INTO train_seat VALUES (... train_number_id=1007 ...)
     *     → Sharding-JDBC 拦截 → 取出 train_number_id=1007
     *     → 调 doSharding(available, shardingValue)
     *     → determineDB(1007) → "trainSeatDB2"
     *     → Sharding-JDBC 把 SQL 改写为 INSERT INTO trainSeatDB2.train_seat_7 VALUES (...)
     */
    @Override
    public String doSharding(
            Collection<String> availableTargetNames,               // 所有可用库名列表（框架传入）
            PreciseShardingValue<Integer> shardingValue) {         // 分片键的值（框架传入）

        String actualDbName = determineDB(shardingValue.getValue());  // 算出目标库名

        // 安全检查：算出的库名是否在配置中存在（防止路由到不存在的库）
        if (availableTargetNames.contains(actualDbName)) {
            return actualDbName;   // 返回库名，框架自动改写 SQL 路由过去
        }

        // 走到这里说明算出的库名不在配置中 → 抛异常，插入失败
        throw new IllegalArgumentException("分库路由失败，目标库 " + actualDbName + " 不在可用库列表中");
    }
}
