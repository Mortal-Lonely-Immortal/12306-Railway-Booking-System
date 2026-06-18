package com.next.exception;

/**
 * 业务异常（BusinessException = 业务 + 异常）
 *
 * 和 ParamException 的区别：
 *   ParamException    = 参数校验不通过，属于请求本身有问题
 *   BusinessException = 业务逻辑执行不下去，比如"余票不足""订单已过期""座位已售出"
 *
 * 继承 RuntimeException（运行时异常）的好处：
 *   不需要在方法上写 throws，代码调用链不用每层都声明抛异常。
 *   由全局异常处理器统一捕获，转成前端能看懂的 JSON 错误信息。
 */
public class BusinessException extends RuntimeException {

    /** 只传错误消息（最常用） */
    public BusinessException() {
        super();
    }

    /** 传错误消息 */
    public BusinessException(String message) {
        super(message);
    }

    /** 传错误消息 + 原始异常（把另一个异常包装进来，保留调用链） */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }

    /** 只传原始异常 */
    public BusinessException(Throwable cause) {
        super(cause);
    }

    /**
     * 全参构造（一般用不到，留着给需要精细控制异常行为的场景）
     *
     * @param enableSuppression    是否启用异常抑制（try-with-resources 里的附加异常是否记录）
     * @param writableStackTrace   是否填充调用栈（false = 省性能，某些高频但可忽略的异常场景用）
     */
    protected BusinessException(String message, Throwable cause,
                                boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
