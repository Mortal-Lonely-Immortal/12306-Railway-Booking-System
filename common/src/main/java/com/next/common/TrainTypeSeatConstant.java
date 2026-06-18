package com.next.common;

// HashBasedTable：Guava 提供的二维表（类似 Excel，有行键+列键+值，两个键锁定一个格子）
import com.google.common.collect.HashBasedTable;
// Lists：Guava 的列表工具类，Lists.newArrayList() 是 new ArrayList<>() 的简写
import com.google.common.collect.Lists;
// Maps：Guava 的 Map 工具类
import com.google.common.collect.Maps;
// Table：Guava 二维表接口，<行键类型, 列键类型, 值类型>
import com.google.common.collect.Table;
// SimpleEntry：Java 标准库提供的简单键值对（一对值），这里用来存"起始座位号~结束座位号"的范围
import java.util.AbstractMap.SimpleEntry;

import java.util.List;
import java.util.Map;

/**
 * 车型与座位布局常量
 *
 * 作用：记录每种车型（CRH2、CRH5）的车厢/排/座位布局。
 * 后面生成 train_seat 表数据时，根据这里定义的结构来逐车厢逐排逐座生成。
 *
 * 核心数据结构：
 *
 *   Table<Integer, Integer, SimpleEntry<Integer, Integer>>
 *     ↑ 车厢号  ↑ 排号    ↑ 这一排的座位起止号（如 1~5，表示这排有 5 个座，编号 1 到 5）
 *
 *   例：crh2Table.get(1, 3) → SimpleEntry(11, 15)
 *       → CRH2 的第 1 车厢第 3 排，座位号从 11 到 15（5 个座）
 *
 * 为什么默认是 5 个座？
 *   二等座一排 5 座（A/B/C/D/F），少数车厢/排只有 4 座或 3 座（如餐车、一等座车厢）。
 *   crh2SpecialTable 记录这些"非 5 座"的特殊排。
 */
public class TrainTypeSeatConstant {

    /**
     * CRH2 车型座位表：<车厢, 排, 座位起止号>
     * 如 (1, 1) → (1, 5) 表示第 1 车厢第 1 排，座位号为 1~5
     */
    private static Table<Integer, Integer, SimpleEntry<Integer, Integer>> crh2Table = HashBasedTable.create();

    /**
     * CRH2 特殊座位数表：记录那些"不是 5 座"的车厢和排
     * 如 (7, 1) → 4 表示第 7 车厢第 1 排只有 4 个座
     */
    private static Table<Integer, Integer, Integer> crh2SpecialTable = HashBasedTable.create();

    /**
     * CRH2 每节车厢的排数（下标 = 车厢号，值 = 该车厢有多少排）
     * 下标 0 是占位用的 0，实际从 1 开始：
     *   1 号车厢 11 排、2 号车厢 20 排、3 号 17 排... 共 16 节车厢
     */
    private static List<Integer> crh2CarriageRowTotal = Lists.newArrayList(
        0, 11, 20, 17, 20, 11, 20, 13, 13, 11, 20, 17, 20, 11, 20, 13, 13);

    /** CRH5 车型座位表：<车厢, 排, 座位起止号> */
    private static Table<Integer, Integer, SimpleEntry<Integer, Integer>> crh5Table = HashBasedTable.create();

    /** CRH5 特殊座位数表：记录"不是 5 座"的车厢和排 */
    private static Table<Integer, Integer, Integer> crh5SpecialTable = HashBasedTable.create();

    /**
     * CRH5 每节车厢的排数（下标 = 车厢号）
     * 共 16 节车厢，如 1 号车厢 15 排、7 号车厢 9 排等
     */
    private static List<Integer> crh5CarriageRowTotal = Lists.newArrayList(
        0, 15, 19, 19, 19, 19, 9, 16, 15, 15, 19, 19, 19, 19, 9, 16, 15);

    /**
     * 车型 → 该车型的座位表
     * 如 carriageMap.get(TrainType.CRH2) → crh2Table（上面定义的二维表）
     */
    private static Map<TrainType, Table<Integer, Integer, SimpleEntry<Integer, Integer>>> carriageMap = Maps.newConcurrentMap();

    /**
     * 车型 + 车厢 → 该车厢的座位等级
     * 如 (CRH2, 1) → TOP_GRADE（特等座），(CRH2, 2) → GRADE_1（一等座）
     * 没记录的车厢默认是 GRADE_2（二等座）
     */
    private static Table<TrainType, Integer, TrainSeatLevel> seatCarriageLevelTable = HashBasedTable.create();

    /**
     * static 代码块：类加载时就执行一次，把两种车型的座位布局全部算好
     *
     * 算法思路：
     *   1. 先标出"特殊排"（不是 5 座的排）
     *   2. 遍历每节车厢的每一排，算出座位起止编号
     *   3. 把这些结构存起来，等生成座位时直接查表用
     */
    static {

        // ==================== CRH2 初始化 ====================

        // 标记特殊车厢：7号车厢的前12排每排4座，15号车厢前12排每排4座
        for (int row = 1; row <= 12; row++) {
            crh2SpecialTable.put(7, row, 4);     // 7车厢第row排→4座
            crh2SpecialTable.put(15, row, 4);    // 15车厢第row排→4座
        }
        crh2SpecialTable.put(7, 13, 3);          // 7车厢第13排→3座
        crh2SpecialTable.put(7, 13, 3);          // 同上（和第40行重复，保留原样）
        crh2SpecialTable.put(8, 1, 4);           // 8车厢第1排→4座（餐车）
        crh2SpecialTable.put(16, 1, 4);          // 16车厢第1排→4座

        // 遍历 CRH2 的每节车厢
        for (int carriage = 1; carriage < crh2CarriageRowTotal.size(); carriage++) {
            int order = 0;  // 座位累计计数器，每节车厢从 0 开始重算
            // 遍历该车厢的每一排
            for (int row = 1; row <= crh2CarriageRowTotal.get(carriage); row++) {
                int count = 5;  // 默认一排 5 座（二等座）
                // 查一下这排是不是特殊排（只有 3 或 4 座）
                if (crh2SpecialTable.contains(carriage, row)) {
                    count = crh2SpecialTable.get(carriage, row);
                }
                // 存入：(车厢, 排) → (起始号, 结束号)
                //   例：第1车厢第1排，order=0 → (1, 5)，第2排 order=5 → (6, 10)
                crh2Table.put(carriage, row,
                    new SimpleEntry<>(order + 1, order + count));
                order += count;  // 累加，下一排的起始号接在这一排结束号后面
            }
        }

        // ==================== CRH5 初始化 ====================

        // 标记特殊车厢：8号和16号车厢的前15排每排4座
        for (int row = 1; row <= 15; row++) {
            crh5SpecialTable.put(8, row, 4);
            crh5SpecialTable.put(16, row, 4);
        }
        // CRH5 有驾驶室/餐车等，几节车厢第1排座位数不标准
        crh5SpecialTable.put(1, 1, 4);
        crh5SpecialTable.put(2, 1, 3);
        crh5SpecialTable.put(3, 1, 3);
        crh5SpecialTable.put(4, 1, 3);
        crh5SpecialTable.put(5, 1, 3);
        crh5SpecialTable.put(6, 1, 3);
        crh5SpecialTable.put(6, 9, 4);       // 6车厢第9排→4座
        crh5SpecialTable.put(7, 1, 3);
        crh5SpecialTable.put(7, 16, 1);      // 7车厢第16排→1座（最特殊）

        crh5SpecialTable.put(9, 1, 4);
        crh5SpecialTable.put(10, 1, 3);
        crh5SpecialTable.put(11, 1, 3);      // ← 你之前漏了这行
        crh5SpecialTable.put(12, 1, 3);
        crh5SpecialTable.put(13, 1, 3);
        crh5SpecialTable.put(14, 1, 3);
        crh5SpecialTable.put(14, 9, 4);      // 14车厢第9排→4座
        crh5SpecialTable.put(15, 1, 3);
        crh5SpecialTable.put(15, 16, 1);     // 15车厢第16排→1座

        // 遍历 CRH5 的每节车厢
        for (int carriage = 1; carriage < crh5CarriageRowTotal.size(); carriage++) {
            int order = 0;
            // 遍历该车厢的每一排
            for (int row = 1; row <= crh5CarriageRowTotal.get(carriage); row++) {
                int count = 5;
                if (crh5SpecialTable.contains(carriage, row)) {
                    count = crh5SpecialTable.get(carriage, row);
                }
                crh5Table.put(carriage, row,
                    new SimpleEntry<>(order + 1, order + count));
                order += count;
            }
        }

        // 车型 → 座位表的映射（调用 getTable(type) 时从这里取）
        carriageMap.put(TrainType.CRH2, crh2Table);
        carriageMap.put(TrainType.CRH5, crh5Table);

        // 每节车厢的座位等级
        // CRH2：1号车厢是特等座，2号车厢是一等座，其余默认二等座（看 getSeatLevel 方法）
        seatCarriageLevelTable.put(TrainType.CRH2, 1, TrainSeatLevel.TOP_GRADE);
        seatCarriageLevelTable.put(TrainType.CRH2, 2, TrainSeatLevel.GRADE_1);

        // CRH5：倒数第1节是特等座，倒数第2节是一等座，其余默认二等座
        //   crh5CarriageRowTotal.size() - 1 = 最后一节车厢号
        seatCarriageLevelTable.put(TrainType.CRH5, crh5CarriageRowTotal.size() - 1,
            TrainSeatLevel.TOP_GRADE);
        seatCarriageLevelTable.put(TrainType.CRH5, crh5CarriageRowTotal.size() - 2,
            TrainSeatLevel.GRADE_1);
    }

    /**
     * 根据车型获取该车型的座位布局表
     *
     * @param type  车型（TrainType.CRH2 或 TrainType.CRH5）
     * @return      该车型的 <车厢, 排, 座位起止号> 二维表
     */
    public static Table<Integer, Integer, SimpleEntry<Integer, Integer>> getTable(TrainType type) {
        return carriageMap.get(type);
    }

    /**
     * 根据车型 + 车厢号获取该车厢的座位等级
     *
     * 查 seatCarriageLevelTable，如果该车厢没有单独配置等级（如 CRH2 的 3~16 车厢），
     * 则返回 GRADE_2（二等座）作为默认值。
     *
     * @param trainType  车型
     * @param carriage   车厢号
     * @return           该车厢的座位等级
     */
    public static TrainSeatLevel getSeatLevel(TrainType trainType, Integer carriage) {
        if (seatCarriageLevelTable.contains(trainType, carriage)) {
            return seatCarriageLevelTable.get(trainType, carriage);  // 有记录→返回
        }
        return TrainSeatLevel.GRADE_2;  // 没记录→默认二等座
    }
}

