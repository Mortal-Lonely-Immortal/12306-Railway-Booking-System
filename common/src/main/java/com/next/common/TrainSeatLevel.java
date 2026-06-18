package com.next.common;

// @Getter：Lombok 注解，编译时给所有字段自动生成 public 的 getXxx() 方法
//   枚举里每个字段都有 getter 可调，如 TrainSeatLevel.GRADE_1.getDesc() → "一等座，1排4座"
import lombok.Getter;

/**
 * 座位等级枚举（枚举：一种特殊的类，它的对象在类内部提前创建好，外部不能 new，只能用它提供的现成实例）
 *
 * 为什么用枚举而不是 class？
 *   座位等级就那么几种（特等座、一等座、二等座），不会运行时新增。
 *   如果用 class，任何人可以 new TrainSeatLevel(99, "乱七八糟") 造出不合法等级。
 *   枚举把可用的几个值写死，代码里直接用 TrainSeatLevel.GRADE_1，安全、可读、不会写错。
 *
 * 枚举常量（类内部提前创建好的对象）：
 *   TOP_GRADE → level=0 "特等座"，一排 3 座，只有高铁/动车有
 *   GRADE_1   → level=1 "一等座"，一排 4 座
 *   GRADE_2   → level=2 "二等座"，一排 5 座，最常见
 *
 * 怎么用：
 *   TrainSeatLevel level = TrainSeatLevel.GRADE_1;     // 拿到一等座这个枚举对象
 *   int code = level.getLevel();                        // 1
 *   String text = level.getDesc();                      // "一等座，1排4座"
 *
 * 枚举也有构造方法：
 *   TrainSeatLevel(int level, String desc) 会在类加载时自动调用，
 *   分别给 TOP_GRADE、GRADE_1、GRADE_2 三个对象设值。
 *   这些对象存在 JVM 内存里，全局就这 3 个实例（单例），不会多也不会少。
 */
@Getter
public enum TrainSeatLevel {          // enum 关键字，不是 class

    TOP_GRADE(0, "特等座，商务座，1排3座"),   // 枚举常量之间用逗号分隔
    GRADE_1(1, "一等座，1排4座"),            // 最后一个常量末尾逗号可加可不加
    GRADE_2(2, "二等座，1排5座");            // 分号后面才能写字段和方法

    /** 等级编号（数据库里存的数字 0/1/2） */
    int level;
    /** 等级描述（中文说明，如"二等座，1排5座"） */
    String desc;

    /**
     * 枚举构造方法
     * 每个枚举常量 TOP_GRADE(0, "特等座...") 实际上就是调了这个构造方法：
     *   new TrainSeatLevel(0, "特等座，商务座，1排3座")
     *
     * 枚举的构造方法一定用 private（此处省略了，因为 enum 默认就是 private），
     * 外部不能 new，只能用它定义好的那几个常量。
     */
    TrainSeatLevel(int level, String desc) {
        this.level = level;   // 给字段赋值，如 GRADE_2 的 level=2
        this.desc = desc;     // 给字段赋值，如 GRADE_2 的 desc="二等座，1排5座"
    }
}
