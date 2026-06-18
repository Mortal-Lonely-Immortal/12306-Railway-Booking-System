package com.next.common;

// @Getter（取值器注解）：Lombok 注解，编译时自动给所有字段生成 public get 方法
//   如自动生成 getId() 和 getDesc()，不用手写
import lombok.Getter;

/**
 * 错误码枚举（Error = 错误，Code = 代码/编号，ErrorCode = 错误码）
 *
 * 为什么用枚举（enum）而不用常量类？
 *   枚举把"错误编号 + 错误描述"绑在一起，写代码时只能选 SYSTEM_ERROR 或 USER_NOT_LOGIN，
 *   不会传错 int 值。用常量类的话，id 和 desc 分开定义，容易对不上。
 *
 * 怎么调用：
 *   ErrorCode code = ErrorCode.USER_NOT_LOGIN;    // 拿枚举常量
 *   code.getId();    → 2                          // 取错误编号
 *   code.getDesc();  → "用户未登录"               // 取错误描述
 *
 * enum 语法要点：
 *   枚举是一种特殊的类，它的每个值（如 SYSTEM_ERROR）都是本类的一个 static final 实例。
 *   枚举常量后面的括号 = 调构造器：SYSTEM_ERROR(1, "系统异常") = new ErrorCode(1, "系统异常")
 *
 *   枚举的构造器默认就是 private（私有的），不用写 private 也是私有的——
 *   你外部不能 new ErrorCode(...)，只能通过 ErrorCode.SYSTEM_ERROR 拿现成的实例。
 */
@Getter
public enum ErrorCode {

    // 枚举常量（枚举 = enum，常量 = 固定不变的值）
    SYSTEM_ERROR(1, "系统异常"),          // (1, "系统异常") = 调构造器 new ErrorCode(1, "系统异常")
    USER_NOT_LOGIN(2, "用户未登录");      // 英文分号结尾——枚举常量定义完了

    /**
     * 枚举构造器（构造 = Constructor = new 对象时调用）
     *
     * 语法：不用写 public/private，枚举构造器默认且只能 private
     *   因为枚举的实例只能在类内部定义（上面那行 SYSTEM_ERROR 和 USER_NOT_LOGIN），
     *   外部不允许 new ErrorCode(...)，保证唯一实例
     *
     * @param id    错误编号（int 类型），如 1=系统异常、2=用户未登录
     * @param desc  错误描述（desc = description 缩写），给人看的错误文案
     */
    ErrorCode(int id, String desc) {
        this.id = id;      // this.id = 当前对象的 id 字段；id = 构造器参数传进来的值
        this.desc = desc;
    }

    /** 错误编号（如 1=系统异常、2=用户未登录） */
    int id;
    /** 错误描述（给人看的文案，如"系统异常"） */
    String desc;
}
