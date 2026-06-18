package com.next.db;

/**
 * 数据源常量接口
 *
 * 作用：给每个数据源定义一个唯一的名字（Bean 名称），避免在代码里硬编码字符串。
 *       用常量写错时编译器会报错，用字符串写错只会在运行时炸。
 *
 * 三个配置类通过 @Qualifier(DataSources.XXX) 引用这些常量来注入对应的数据源：
 *   BasicDataSourceConfig → 主库 MASTER_DB / 从库 SLAVE_DB
 *   OrderDataSourceConfig → 订单库 TRAIN_ORDER_DB
 *   SeatDataSourceConfig → 座位库 TRAIN_SEAT_DB_1 ~ TRAIN_SEAT_DB_5（分库分表）
 */
public interface DataSources {

    /** 主库（读写） */
    String MASTER_DB = "masterDB";

    /** 从库（只读，轮询负载均衡） */
    String SLAVE_DB = "slaveDB";

    /** 订单库（独立库，存放 train_order 和 train_order_detail） */
    String TRAIN_ORDER_DB = "trainOrderDB";

    /** 座位分库 1，对应 train_seat_1 和 train_seat_6 */
    String TRAIN_SEAT_DB_1 = "trainSeatDB1";

    /** 座位分库 2，对应 train_seat_2 和 train_seat_7 */
    String TRAIN_SEAT_DB_2 = "trainSeatDB2";

    /** 座位分库 3，对应 train_seat_3 和 train_seat_8 */
    String TRAIN_SEAT_DB_3 = "trainSeatDB3";

    /** 座位分库 4，对应 train_seat_4 和 train_seat_9 */
    String TRAIN_SEAT_DB_4 = "trainSeatDB4";

    /** 座位分库 5，对应 train_seat_5 和 train_seat_10 */
    String TRAIN_SEAT_DB_5 = "trainSeatDB5";
}
