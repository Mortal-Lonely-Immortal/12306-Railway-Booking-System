package com.next.db;

// PreciseShardingAlgorithm：精确分片算法接口，实现它来定义自己的分库/分表规则
import io.shardingsphere.api.algorithm.sharding.standard.PreciseShardingAlgorithm;
// PreciseShardingValue：封装了分片键的值（如 train_number_id=1007），算法从中取值来计算路由
import io.shardingsphere.api.algorithm.sharding.PreciseShardingValue;

import java.util.Collection;  // Java 集合框架的接口（List、Set 等的父接口）

/**
 * 座位表分表算法
 *
 * 和分库算法的区别：
 *   分库算法：train_number_id % 5 → 路由到 5 个库之一（DB1 ~ DB5）
 *   分表算法：train_number_id % 10 → 路由到 10 张表之一（train_seat_1 ~ train_seat_10）
 *
 * 路由规则：train_number_id % 10 → 余数 1→表1, 2→表2 ... 0→表10（余 0 算作 10）
 *   例：train_number_id = 1007 → 1007 % 10 = 7 → 路由到 train_seat_7
 *   例：train_number_id = 1020 → 1020 % 10 = 0 → 路由到 train_seat_10
 *
 * 最终落点：由分库算法 + 分表算法共同决定
 *   train_number_id = 1007 → 分库→DB2 + 分表→train_seat_7 → trainSeatDB2.train_seat_7
 */
public class TrainSeatTableShardingAlgorithm implements PreciseShardingAlgorithm<Integer> {

    /** 表名前缀，拼接后得 train_seat_1、train_seat_2 ... train_seat_10 */
    private static final String PREFIX = "train_seat_";

    /**
     * 核心计算：把分片键的值算成对应的表编号（1~10）
     *
     * @param val  分片键的值，即 train_number_id（如 1007）
     * @return     完整表名，如 "train_seat_7"
     *
     * 算法：val % 10，余数 0 → 编号 10，其余 → 编号 1~9
     *   为什么要 0→10 而不是 0→0？表名是 train_seat_1~train_seat_10，没有 train_seat_0
     */
    private String determineTable(int val) {
        int table = val % 10;       // 取模，结果 0~9
        if (table == 0) {
            table = 10;             // 余数 0 → 编号 10
        }
        return PREFIX + table;      // "train_seat_" + 编号 → "train_seat_7"
    }

    /**
     * 分表算法入口（Sharding-JDBC 框架自动调用）
     *
     * @param availableTargetNames  所有可用的实际表名（配置里的 10 张表）
     * @param shardingValue         封装了分片键的值（train_number_id）
     * @return                      最终路由到的表名（如 "train_seat_7"）
     *
     * 调用链路：
     *   INSERT INTO train_seat VALUES (..., train_number_id=1007, ...)
     *     → 分库算法算出 trainSeatDB2
     *     → 分表算法调 doSharding → determineTable(1007) → "train_seat_7"
     *     → 最终 SQL 落到 trainSeatDB2.train_seat_7
     */
    @Override
    public String doSharding(
            Collection<String> availableTargetNames,               // 所有可用表名（框架传入）
            PreciseShardingValue<Integer> shardingValue) {         // 分片键的值（框架传入）

        String actualTableName = determineTable(shardingValue.getValue());  // 算出目标表名

        // 安全检查：算出的表名是否在配置中存在
        if (availableTargetNames.contains(actualTableName)) {
            return actualTableName;  // 返回表名，框架自动改写 SQL 路由过去
        }

        // 算出的表名不在配置中 → 抛异常，插入失败
        throw new IllegalArgumentException("分表路由失败，目标表 " + actualTableName + " 不在可用表列表中");
    }
}
