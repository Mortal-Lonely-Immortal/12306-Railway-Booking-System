package com.next.common;

import lombok.Getter;

/**
 * 列车车型枚举
 *
 * CRH 是中国高铁品牌名（China Railway High-speed，即"和谐号"），车型不同，座位总数不同。
 * 这个枚举用来标识某趟车次用的是哪种车型，从而知道该车有多少座位可以卖。
 *
 * 枚举常量说明：
 *   CRH2  → 1220 个座位（约 1排5座 × 8节车厢 × 每节...）
 *   CRH5  → 1244 个座位（比 CRH2 多 24 个）
 *
 * 怎么用：
 *   生成座位时：这趟车是 CRH2 → 按 1220 个座位生成 train_seat 记录
 *   卖票扣座时：这趟车是 CRH5 → 最多卖 1244 张坐票
 */
@Getter
public enum TrainType {

    CRH2(1222),   // CRH2 车型，1222 个座位
    CRH5(1244);   // CRH5 车型，1244 个座位

    /** 该车型的座位总数（决定了这趟车能卖多少张坐票） */
    int count;

    /** 枚举构造方法，每个枚举常量后面的括号里的数字作为 count 传进来 */
    TrainType(int count) {
        this.count = count;
    }

    /**
     * 兼容数据库中中文车型名（如"动车"→CRH2, "高速/普快/特快"→CRH5）
     */
    public static TrainType fromDbValue(String dbValue) {
        if (dbValue == null) return CRH2;
        switch (dbValue) {
            case "动车": return CRH2;
            default: return CRH5;
        }
    }

}
