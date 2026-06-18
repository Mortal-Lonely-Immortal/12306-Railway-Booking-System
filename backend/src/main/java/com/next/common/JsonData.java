package com.next.common;

// @Getter（获取器）：Lombok 注解，给所有字段自动生成 public getXxx() 方法
import lombok.Getter;
// @Setter（设置器）：Lombok 注解，给所有字段自动生成 public setXxx() 方法
import lombok.Setter;

/**
 * 统一返回结果类（统一 = 项目中所有接口返回给前端的 JSON 格式都一样）
 *
 * 为什么需要这个类？
 *   没有它，每个接口返回的 JSON 格式不同，前端要适配 N 种写法。
 *   有了它，所有接口统一返回 {ret: true/false, code: 0/1, msg: "...", data: {...}}，
 *   前端拿到先看 ret，true 取 data，false 取 msg 提示用户。
 *
 * 字段说明：
 *   ret  = true=成功 / false=失败（前端用这个决定是展示数据还是弹窗报错）
 *   code = 状态码，0=成功 1=系统错误 其他=业务错误码（自定义各类错误场景）
 *   msg  = 文字提示，失败时告诉用户"发生了什么"，如"余票不足"
 *   data = 真正的业务数据，成功时才有内容，如查出的座位列表
 *
 * 返回的 JSON 长这样：
 *   成功 → {"ret":true, "code":0, "data":{...}}
 *   失败 → {"ret":false, "code":1, "msg":"系统异常，请稍后重试"}
 *
 * 怎么用（不用 new，用静态工厂方法）：
 *   JsonData.success(seatList)       → 成功 + 带数据
 *   JsonData.success()               → 成功 + 无数据
 *   JsonData.success(data, "提示")    → 成功 + 带数据 + 带消息
 *   JsonData.fail("余票不足")         → 失败 + 消息（code 自动=1）
 *   JsonData.fail(1001, "订单过期")   → 失败 + 自定义错误码 + 消息
 */
@Getter                          // 给所有字段生成 getter
@Setter                          // 给所有字段生成 setter
public class JsonData {

    /** 系统错误标识码，1 = 系统异常（区别于客户端传参错误、业务逻辑错误等） */
    private final static int SYSTEM_ERROR = 1;

    /** ret = 结果（result 的缩写），true=成功 false=失败，前端第一眼就看这个字段 */
    private boolean ret;

    /** msg = 消息（message 的缩写），失败时写给用户看的提示文字 */
    private String msg;

    /** data = 数据，成功时放业务数据（查出的列表、对象等），失败时通常为空 */
    private Object data;

    /** code = 状态码（业务层面的编号），0=成功 1=系统错误，其他数字自定义含义 */
    private int code = 0;  // 默认 0（成功），失败时会被改成 1 或别的错误码

    /**
     * 构造方法（一般不直接调，用下面静态工厂方法）
     * @param ret  true=成功 false=失败
     */
    public JsonData(boolean ret) {
        this.ret = ret;
    }

    // ==================== 成功类工厂方法 ====================

    /** 成功（无数据）：比如删了一条记录，不需要返回内容 */
    public static JsonData success() {
        return new JsonData(true);              // ret=true，code 默认 0（成功）
    }

    /** 成功 + 数据：最常用，比如查出的列表、查出的对象 */
    public static JsonData success(Object data) {
        JsonData jsonData = new JsonData(true);
        jsonData.data = data;                   // 把数据挂上去
        return jsonData;
    }

    /** 成功 + 数据 + 自定义消息：比如"导入成功，共处理 100 条"这种需要额外说明的场景 */
    public static JsonData success(Object data, String msg) {
        JsonData jsonData = new JsonData(true);
        jsonData.data = data;
        jsonData.msg = msg;
        return jsonData;
    }

    // ==================== 失败类工厂方法 ====================

    /** 失败（系统错误）：传错误消息，code 自动设为 1（系统错误） */
    public static JsonData fail(String msg) {
        JsonData jsonData = new JsonData(false);   // ret=false
        jsonData.code = SYSTEM_ERROR;               // code = 1
        jsonData.msg = msg;
        return jsonData;
    }

    /** 失败 + 自定义错误码 + 消息：业务错误和系统错误区分开，code 自定义如 1001=订单过期 */
    public static JsonData fail(int code, String msg) {
        JsonData jsonData = new JsonData(false);
        jsonData.code = code;                       // 自定义错误码
        jsonData.msg = msg;
        return jsonData;
    }

}