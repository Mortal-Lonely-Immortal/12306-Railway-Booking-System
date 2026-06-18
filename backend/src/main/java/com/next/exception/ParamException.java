package com.next.exception;

/**
 * 参数异常（Param = Parameter = 参数，Exception = 异常）
 *
 * 什么时候抛？
 *   BeanValidator.check() 校验前端传来的参数，校验不通过就抛这个异常。
 *   比如 pageNo 传了 0 或负数 → @Min(1) 校验失败 → 抛 ParamException
 *
 * 和 BusinessException 的区别：
 *   ParamException    → 参数不合法，"你传的数据不对"
 *   BusinessException → 业务逻辑卡住了，"你传的数据格式对但业务上行不通"
 *
 * 为什么不写 throws，调用的地方不用 try/catch 也能编译通过？
 *   继承了 RuntimeException（运行时异常），Java 编译器不强求你处理。
 *   直接往上抛，由全局异常处理器捞回来，返回错误信息给前端。
 */
public class ParamException extends RuntimeException {

    /**
     * 无参构造（一般不直接用，留个口子）
     */
    public ParamException() {
        super();                        // 调 RuntimeException() 无参构造
    }

    /**
     * 最常用的：传错误消息
     * 如 new ParamException("{\"pageNo\":\"当前页码不合法\"}")
     */
    public ParamException(String message) {
        super(message);                 // 把消息存进父类，父类负责保管
    }

    /**
     * 错误消息 + 原始异常（把一个异常包进 ParamException 继续往上抛）
     *
     * @param cause  原始异常，调用 getCause() 能拿回来
     */
    public ParamException(String message, Throwable cause) {
        super(message, cause);          // 消息 + 原因一起给父类
    }

    /**
     * 只包原始异常，不写新消息
     */
    public ParamException(Throwable cause) {
        super(cause);
    }

    /**
     * 全参构造（一般不调，留口子给极端场景）
     *
     * @param enableSuppression   是否启用异常抑制（少见，try-with-resources 场景用）
     * @param writableStackTrace  是否写调用栈（关掉省性能，但定位 bug 会变难）
     */
    protected ParamException(String message, Throwable cause,
                             boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}