package com.next.db;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 分库分表路由算法单元测试
 *
 * 验证 train_number_id → DB编号 / 表编号 的映射是否正确，
 * 这是座位数据写入和查询的核心路由逻辑，路由错误会导致数据读写失败。
 */
class TrainSeatShardingTest {

    private final TrainSeatDatabaseShardingAlgorithm dbAlgo = new TrainSeatDatabaseShardingAlgorithm();
    private final TrainSeatTableShardingAlgorithm tableAlgo = new TrainSeatTableShardingAlgorithm();

    // ==================== 分库算法测试 ====================

    @ParameterizedTest
    @CsvSource({
        // train_number_id, 期望库名
        "1,     trainSeatDB1",
        "2,     trainSeatDB2",
        "3,     trainSeatDB3",
        "4,     trainSeatDB4",
        "5,     trainSeatDB5",   // 5 % 5 = 0 → DB5
        "6,     trainSeatDB1",   // 新一轮循环
        "10,    trainSeatDB5",   // 10 % 5 = 0 → DB5
        "1007,  trainSeatDB2",   // 1007 % 5 = 2
        "6623,  trainSeatDB3",   // 6623 % 5 = 3
    })
    @DisplayName("分库路由：train_number_id % 5 → trainSeatDB1~5（余0→DB5）")
    void databaseSharding(int trainNumberId, String expectedDbName) {
        Collection<String> availableDbs = Arrays.asList(
            "trainSeatDB1", "trainSeatDB2", "trainSeatDB3", "trainSeatDB4", "trainSeatDB5"
        );
        String actual = dbAlgo.doSharding(availableDbs,
            new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                "train_seat", "train_number_id", trainNumberId));
        assertEquals(expectedDbName, actual,
            "train_number_id=" + trainNumberId + " 应路由到 " + expectedDbName);
    }

    @Test
    @DisplayName("分库路由：所有合法train_number_id都能落在1~5内")
    void allIdsMapToValidDb() {
        Collection<String> availableDbs = new HashSet<>(Arrays.asList(
            "trainSeatDB1", "trainSeatDB2", "trainSeatDB3", "trainSeatDB4", "trainSeatDB5"
        ));
        for (int id = 1; id <= 10000; id++) {
            String db = dbAlgo.doSharding(availableDbs,
                new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                    "train_seat", "train_number_id", id));
            assertTrue(availableDbs.contains(db),
                "id=" + id + " 路由到 " + db + "，不在可用库列表中");
        }
    }

    @Test
    @DisplayName("分库路由：5个库负载均匀（1~10000 各库分配数相差 ≤ 1）")
    void shardingIsBalanced() {
        int[] counts = new int[6]; // index 0 unused
        Collection<String> availableDbs = Arrays.asList(
            "trainSeatDB1", "trainSeatDB2", "trainSeatDB3", "trainSeatDB4", "trainSeatDB5"
        );
        for (int id = 1; id <= 10000; id++) {
            String db = dbAlgo.doSharding(availableDbs,
                new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                    "train_seat", "train_number_id", id));
            int num = Integer.parseInt(db.substring(db.length() - 1));
            counts[num]++;
        }
        // 每个库应精确分配到 2000 个（10000 / 5）
        for (int i = 1; i <= 5; i++) {
            assertEquals(2000, counts[i], "DB" + i + " 应分配 2000 个，实际 " + counts[i]);
        }
    }

    // ==================== 分表算法测试 ====================

    @ParameterizedTest
    @CsvSource({
        // train_number_id, 期望表名
        "1,     train_seat_1",
        "2,     train_seat_2",
        "9,     train_seat_9",
        "10,    train_seat_10",  // 10 % 10 = 0 → table10
        "20,    train_seat_10",  // 20 % 10 = 0 → table10
        "1007,  train_seat_7",   // 1007 % 10 = 7
        "6623,  train_seat_3",   // 6623 % 10 = 3
    })
    @DisplayName("分表路由：train_number_id % 10 → train_seat_1~10（余0→表10）")
    void tableSharding(int trainNumberId, String expectedTableName) {
        Collection<String> availableTables = Arrays.asList(
            "train_seat_1", "train_seat_2", "train_seat_3", "train_seat_4", "train_seat_5",
            "train_seat_6", "train_seat_7", "train_seat_8", "train_seat_9", "train_seat_10"
        );
        String actual = tableAlgo.doSharding(availableTables,
            new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                "train_seat", "train_number_id", trainNumberId));
        assertEquals(expectedTableName, actual,
            "train_number_id=" + trainNumberId + " 应路由到 " + expectedTableName);
    }

    @Test
    @DisplayName("分表路由：10张表负载均匀")
    void tableShardingIsBalanced() {
        int[] counts = new int[11]; // index 0 unused
        Collection<String> availableTables = Arrays.asList(
            "train_seat_1", "train_seat_2", "train_seat_3", "train_seat_4", "train_seat_5",
            "train_seat_6", "train_seat_7", "train_seat_8", "train_seat_9", "train_seat_10"
        );
        for (int id = 1; id <= 10000; id++) {
            String tbl = tableAlgo.doSharding(availableTables,
                new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                    "train_seat", "train_number_id", id));
            int num = Integer.parseInt(tbl.substring(tbl.lastIndexOf('_') + 1));
            counts[num]++;
        }
        for (int i = 1; i <= 10; i++) {
            assertEquals(1000, counts[i], "table" + i + " 应分配 1000 个，实际 " + counts[i]);
        }
    }

    // ==================== 组合路由测试 ====================

    @ParameterizedTest
    @CsvSource({
        // train_number_id, 期望 DB编号, 期望表编号
        "1,     1, 1",
        "2,     2, 2",
        "10,    5, 10",  // 10%5=0→DB5, 10%10=0→table10
        "1007,  2, 7",   // 1007%5=2→DB2, 1007%10=7→table7
        "6623,  3, 3",   // 现有数据：C7855 → db_seat_3.train_seat_3 ✓
    })
    @DisplayName("组合路由：train_number_id 同时决定 DB 和 Table")
    void combinedSharding(int trainNumberId, int expectedDb, int expectedTable) {
        Collection<String> availableDbs = Arrays.asList(
            "trainSeatDB1", "trainSeatDB2", "trainSeatDB3", "trainSeatDB4", "trainSeatDB5"
        );
        Collection<String> availableTables = Arrays.asList(
            "train_seat_1", "train_seat_2", "train_seat_3", "train_seat_4", "train_seat_5",
            "train_seat_6", "train_seat_7", "train_seat_8", "train_seat_9", "train_seat_10"
        );

        String db = dbAlgo.doSharding(availableDbs,
            new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                "train_seat", "train_number_id", trainNumberId));
        String tbl = tableAlgo.doSharding(availableTables,
            new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                "train_seat", "train_number_id", trainNumberId));

        assertEquals("trainSeatDB" + expectedDb, db);
        assertEquals("train_seat_" + expectedTable, tbl);
    }

    @Test
    @DisplayName("非法库名：路由到不在可用列表的库名应抛异常")
    void invalidDbThrowsException() {
        // 提供不包含目标库的列表
        Collection<String> onlyDb1 = Arrays.asList("trainSeatDB1");
        assertThrows(IllegalArgumentException.class, () ->
            dbAlgo.doSharding(onlyDb1,
                new io.shardingsphere.api.algorithm.sharding.PreciseShardingValue<>(
                    "train_seat", "train_number_id", 2)) // id=2 → DB2，但 DB2 不在列表
        );
    }
}
