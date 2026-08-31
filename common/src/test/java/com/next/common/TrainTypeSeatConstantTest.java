package com.next.common;

import com.google.common.collect.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.AbstractMap.SimpleEntry;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 车型座位布局常量测试
 *
 * 验证 CRH2 / CRH5 两种车型的座位表结构是否正确：
 *   车厢数量、每车厢排数、特殊座位数、座位等级分配。
 * 这是座位生成（generate ticket）的基础数据，布局错误会导致座位数量不对。
 */
class TrainTypeSeatConstantTest {

    // ==================== CRH2 测试 ====================

    @Test
    @DisplayName("CRH2：16节车厢")
    void crh2Has16Carriages() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH2);
        long carriageCount = table.rowKeySet().stream().distinct().count();
        assertEquals(16, carriageCount, "CRH2 应有 16 节车厢");
    }

    @Test
    @DisplayName("CRH2：总座位数 = 1220")
    void crh2TotalSeats() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH2);
        int totalSeats = 0;
        for (Table.Cell<Integer, Integer, SimpleEntry<Integer, Integer>> cell : table.cellSet()) {
            SimpleEntry<Integer, Integer> range = cell.getValue();
            totalSeats += range.getValue() - range.getKey() + 1;
        }
        assertEquals(1222, totalSeats, "CRH2 总座位数应为 1222");
    }

    @Test
    @DisplayName("CRH2：第1车厢是特等座（level=0）")
    void crh2Carriage1IsTopGrade() {
        assertEquals(TrainSeatLevel.TOP_GRADE,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH2, 1),
            "CRH2 第1车厢应为特等座");
    }

    @Test
    @DisplayName("CRH2：第2车厢是一等座（level=1）")
    void crh2Carriage2IsGrade1() {
        assertEquals(TrainSeatLevel.GRADE_1,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH2, 2),
            "CRH2 第2车厢应为一等座");
    }

    @Test
    @DisplayName("CRH2：第3~16车厢默认二等座（level=2）")
    void crh2Carriage3PlusIsGrade2() {
        for (int c = 3; c <= 16; c++) {
            assertEquals(TrainSeatLevel.GRADE_2,
                TrainTypeSeatConstant.getSeatLevel(TrainType.CRH2, c),
                "CRH2 第" + c + "车厢应为二等座");
        }
    }

    @Test
    @DisplayName("CRH2：特殊车厢——第7车厢前12排每排4座")
    void crh2SpecialCarriage7() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH2);
        for (int row = 1; row <= 12; row++) {
            SimpleEntry<Integer, Integer> range = table.get(7, row);
            assertNotNull(range, "7车厢第" + row + "排不应为空");
            int seats = range.getValue() - range.getKey() + 1;
            assertEquals(4, seats, "7车厢第" + row + "排应为4座，实际" + seats);
        }
    }

    // ==================== CRH5 测试 ====================

    @Test
    @DisplayName("CRH5：16节车厢")
    void crh5Has16Carriages() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH5);
        long carriageCount = table.rowKeySet().stream().distinct().count();
        assertEquals(16, carriageCount, "CRH5 应有 16 节车厢");
    }

    @Test
    @DisplayName("CRH5：总座位数 = 1244")
    void crh5TotalSeats() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH5);
        int totalSeats = 0;
        for (Table.Cell<Integer, Integer, SimpleEntry<Integer, Integer>> cell : table.cellSet()) {
            SimpleEntry<Integer, Integer> range = cell.getValue();
            totalSeats += range.getValue() - range.getKey() + 1;
        }
        assertEquals(1244, totalSeats, "CRH5 总座位数应为 1244");
    }

    @Test
    @DisplayName("CRH5：最后车厢（16）是特等座，倒数第二（15）是一等座")
    void crh5SeatLevels() {
        assertEquals(TrainSeatLevel.TOP_GRADE,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH5, 16),
            "CRH5 第16车厢应为特等座");
        assertEquals(TrainSeatLevel.GRADE_1,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH5, 15),
            "CRH5 第15车厢应为一等座");
        assertEquals(TrainSeatLevel.GRADE_2,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH5, 1),
            "CRH5 第1车厢应为二等座");
    }

    @Test
    @DisplayName("CRH5：特殊座位——第7车厢第16排仅1座")
    void crh5SpecialRow7_16() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> table = TrainTypeSeatConstant.getTable(TrainType.CRH5);
        SimpleEntry<Integer, Integer> range = table.get(7, 16);
        assertNotNull(range, "CRH5 7车厢16排不应为空");
        int seats = range.getValue() - range.getKey() + 1;
        assertEquals(1, seats, "CRH5 7车厢16排应为1座，实际" + seats);
    }

    // ==================== 边界测试 ====================

    @Test
    @DisplayName("不存在的车厢查座位等级返回默认二等座")
    void unknownCarriageDefaultsToGrade2() {
        assertEquals(TrainSeatLevel.GRADE_2,
            TrainTypeSeatConstant.getSeatLevel(TrainType.CRH2, 99),
            "不存在的车厢号应默认返回二等座");
    }

    @Test
    @DisplayName("两种车型座位表有差异（CRH5 > CRH2）")
    void crh5HasMoreSeatsThanCrh2() {
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> t2 = TrainTypeSeatConstant.getTable(TrainType.CRH2);
        Table<Integer, Integer, SimpleEntry<Integer, Integer>> t5 = TrainTypeSeatConstant.getTable(TrainType.CRH5);
        int s2 = t2.cellSet().stream()
            .mapToInt(c -> c.getValue().getValue() - c.getValue().getKey() + 1).sum();
        int s5 = t5.cellSet().stream()
            .mapToInt(c -> c.getValue().getValue() - c.getValue().getKey() + 1).sum();
        assertTrue(s5 > s2, "CRH5(" + s5 + ") 座位数应多于 CRH2(" + s2 + ")");
    }
}
