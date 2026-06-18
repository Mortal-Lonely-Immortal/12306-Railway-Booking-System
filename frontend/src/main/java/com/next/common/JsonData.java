package com.next.common;

// @Getter（获取器）：Lombok 注解，给所有字段自动生成 public getXxx() 方法
import lombok.Getter;
// @Setter（设置器）：Lombok 注解，给所有字段自动生成 public setXxx() 方法
import lombok.Setter;

/**
 * 统一返回结果类（Json = JSON 格式，Data = 数据，统一 = 项目中所有接口返回格式都一样）
 *
 * 为什么需要这个类？
 *   没有它，每个接口返回的 JSON 格式不同，前端要适配 N 种写法。
 *   有了它，所有接口统一返回 {ret: true/false, code: 0/1, msg: "...", data: {...}}，
 *   前端拿到先看 ret——true 取 data，false 取 msg 弹窗提示用户。
 *
 * 字段说明：
 *   ret  = 结果（ret = result 缩写），true=成功 false=失败，前端第一眼就看它
 *   code = 状态码（code = 编码），0=成功 1=系统错误，后续可扩展业务错误码
 *   msg  = 消息（msg = message 缩写），失败时写给用户看的提示文字
 *   data = 数据，成功时放业务数据（查出的列表、对象等），失败时通常为空
 *
 * 返回的 JSON 长这样：
 *   成功 → {"ret":true,  "code":0, "data":[{...},{...}]}
 *   失败 → {"ret":false, "code":1, "msg":"系统异常，请稍后重试"}
 *
 * 怎么用（不用 new，用静态工厂方法——static factory method = 静态工厂方法）：
 *   JsonData.success(seatList)    → 成功 + 带数据
 *   JsonData.success()            → 成功 + 无数据（如删除操作）
 *   JsonData.error("余票不足")    → 失败 + 消息（code 自动=1）
 */
@Getter
@Setter
public class JsonData {

    /** 系统错误标识码，1 = 系统异常（区别于客户端传参错误、业务逻辑错误等） */
    private final static int SYSTEM_ERROR = 1;

    /** ret = 结果（result 缩写），true=成功 false=失败 */
    private boolean ret;

    /** msg = 消息（message 缩写），失败时给用户看的提示，成功时通常为空 */
    private String msg;

    /** data = 数据，成功时放业务数据（查出的列表、对象），失败时通常为空 */
    private Object data;

    /** code = 状态码，默认 0（成功），失败时改成 1 或自定义错误码 */
    private int code = 0;

    /**
     * 构造器（构造 = Constructor = new 对象时调用的方法）
     *
     * 一般不直接调 new JsonData()，用下面三个静态工厂方法更语义化：
     *   JsonData.success() 一眼看出成功，new JsonData(true) 要看参数才知道 true 是啥意思
     *
     * @param ret  true=成功 false=失败
     */
    public JsonData(boolean ret) {
        this.ret = ret;
    }

    // ==================== 成功类工厂方法 ====================

    /**
     * 成功（无数据）：删了一条记录、更新了状态等不需要返回内容的操作
     *
     * 语法：public static JsonData success() —— static 方法 = 类方法，用 类名.方法名() 直接调，不用 new
     *
     * @return JsonData，ret=true, code=0（默认值）, data=null
     */
    public static JsonData success() {
        return new JsonData(true);              // ret=true，code 默认 0（成功）
    }

    /**
     * 成功 + 数据：最常用，比如查出的列表、查出的对象
     *
     * 语法：Object data —— data 字段类型是 Object（所有类的祖宗），
     *   所以任何 Java 对象都能传进来（List、Map、自定义 Bean……），这叫多态（polymorphism = 多态）
     *
     * @param data  任意类型的业务数据，如 List<TrainSeat>、单个 Bean 等
     * @return      JsonData，ret=true, code=0, data=传入的数据
     */
    public static JsonData success(Object data) {
        JsonData jsonData = new JsonData(true);
        jsonData.data = data;                   // 把数据挂到 data 字段上
        return jsonData;
    }

    /**
     * 失败：传错误消息，code 自动设为 1（系统错误）
     *
     * 语法：new JsonData(false) —— false 传给构造器的 ret 参数，表示失败
     *   jsonData.msg = msg —— 把错误消息挂到 msg 字段上，前端读取后弹窗或展示
     *
     * @param msg  错误消息，如"系统异常，请稍后重试"、"余票不足"
     * @return     JsonData，ret=false, code=1（SYSTEM_ERROR）, msg=错误消息
     */
    public static JsonData error(String msg) {
        JsonData jsonData = new JsonData(false);   // ret=false
        jsonData.code = SYSTEM_ERROR;               // code = 1（系统错误）
        jsonData.msg = msg;                         // 错误消息让前端展示
        return jsonData;
    }

    /**
     * 失败：传错误消息，code 自动设为 1（系统错误）
     *
     * 语法：和 error() 完全一样，只是方法名不同，给调用方多一个常用词可选
     *
     * @return JsonData，ret=false, code=1, msg=错误消息
     */
    public static JsonData fail(String msg) {
        JsonData jsonData = new JsonData(false);
        jsonData.code = SYSTEM_ERROR;
        jsonData.msg = msg;
        return jsonData;
    }

    /**
     * 失败 + 自定义错误码（code = 自定义的数字编号）
     *
     * 什么时候用？
     *   业务错误需要区分类型，前端根据不同的 code 做不同处理（弹窗 vs 跳转 vs 刷新）
     *
     * 例：JsonData.fail(1001, "订单已过期，请重新下单");
     *
     * @param code  自定义错误码，后续可配合 ErrorCode 枚举统一管理
     * @param msg   错误消息
     * @return      JsonData，ret=false, code=自定义码, msg=错误消息
     */
    public static JsonData fail(int code, String msg) {
        JsonData jsonData = new JsonData(false);
        jsonData.code = code;                       // 不用 SYSTEM_ERROR，用调用方传的自定义 code
        jsonData.msg = msg;
        return jsonData;
    }

}
