package com.next.exception;

/**
 * 参数异常（Param = Parameter = 参数，Exception = 异常）
 *
 * 什么时候抛？
 *   BeanValidator.check() 校验前端传来的参数，校验不通过就抛这个异常。
 *   比如 pageNo 传了 0 或负数 → @Min(1) 校验不通过 → 抛 ParamException
 *
 * 和 BusinessException 的区别：
 *   ParamException    → 参数不合法，"你传的数据不对"（格式/范围/必填校验失败）
 *   BusinessException → 业务逻辑卡住了，"数据格式对但业务上行不通"（如用户名已存在）
 *
 * 继承了 RuntimeException（运行时异常），编译时不强制 try/catch，
 * 直接往上抛，由全局异常处理器捞回来，把错误信息转成 JSON 返回给前端。
 */
public class ParamException extends RuntimeException {

    /**
     * 无参构造（构造 = Constructor = new 对象时调用的方法）
     *
     * 语法：public ClassName() { super(); }
     *   super() = 调父类 RuntimeException 的无参构造，把对象初始化交给父类
     *
     * 一般不直接用，留个口子给极端场景
     */
    public ParamException() {
        super();
    }

    /**
     * 最常用的：传错误消息
     *
     * 语法：super(message) = 把消息字符串传给父类保管，调 getMessage() 能拿回来
     *
     * 例：throw new ParamException("{pageNo=当前页码不合法}");
     *
     * @param message  错误消息，通常是校验失败的 Map.toString() 结果
     */
    public ParamException(String message) {
        super(message);
    }

    /**
     * 错误消息 + 原始异常（包一层继续往上抛）
     *
     * 语法：super(message, cause) = 消息和原因一起给父类
     *
     * 什么时候用？
     *   底层抛了异常，但你不希望上层直接接触底层异常类型，
     *   就用 ParamException 包起来，加上参数语义再往上抛。
     *
     * 例：
     *   try { Integer.parseInt(str); } catch (NumberFormatException e) {
     *       throw new ParamException("参数格式错误，期望数字", e);
     *   }
     *
     * @param message  错误消息
     * @param cause    原始异常（cause = 原因），调 getCause() 能追根溯源
     */
    public ParamException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * 只包原始异常，不写新消息
     *
     * 语法：super(cause) = 只把原始异常传给父类，消息从原始异常的 getMessage() 取
     *
     * @param cause  原始异常，如 new ParamException(new NumberFormatException(...))
     */
    public ParamException(Throwable cause) {
        super(cause);
    }

}
