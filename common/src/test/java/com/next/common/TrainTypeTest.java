package com.next.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 车型枚举测试
 *
 * 验证 TrainType.fromDbValue() 的兼容性转换逻辑：
 *   数据库中存中文车型名（"动车"、"高速"、"普快"等），
 *   必须正确映射到 CRH2 / CRH5 枚举值。
 */
class TrainTypeTest {

    @ParameterizedTest
    @CsvSource({
        "动车, CRH2",
        "高速, CRH5",
        "普快, CRH5",
        "特快, CRH5",
        "城际, CRH5",
        "'',   CRH5",   // 空字符串 → default 分支 → CRH5
    })
    @DisplayName("数据库中文车型名 → 枚举转换")
    void fromDbValue(String dbValue, TrainType expected) {
        assertEquals(expected, TrainType.fromDbValue(dbValue),
            "\"" + dbValue + "\" 应映射为 " + expected);
    }

    @Test
    @DisplayName("null → 默认 CRH2")
    void nullDefaultsToCrh2() {
        assertEquals(TrainType.CRH2, TrainType.fromDbValue(null));
    }

    @Test
    @DisplayName("CRH2 座位数 = 1222")
    void crh2SeatCount() {
        assertEquals(1222, TrainType.CRH2.getCount());
    }

    @Test
    @DisplayName("CRH5 座位数 = 1244")
    void crh5SeatCount() {
        assertEquals(1244, TrainType.CRH5.getCount());
    }

    @Test
    @DisplayName("枚举常量数量 = 2（CRH2 + CRH5）")
    void onlyTwoTrainTypes() {
        assertEquals(2, TrainType.values().length,
            "当前系统只支持 CRH2 和 CRH5 两种车型");
    }
}
