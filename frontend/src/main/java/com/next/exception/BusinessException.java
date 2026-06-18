package com.next.exception;

/**
 * 业务异常（Business = 业务，Exception = 异常）
 *
 * 和 ParamException 的区别（什么时候抛哪个）：
 *   ParamException    → 参数不合法，"你传的数据不对"（如 pageNo 传了负数）
 *   BusinessException → 业务逻辑卡住了，"你传的数据格式对但业务上行不通"（如用户名已存在、库存不足）
 *
 * 继承了 RuntimeException（运行时异常 = 编译时不强制 try/catch），
 * 直接往上抛，由全局异常处理器捞回来，返回错误信息给前端。
 */
public class BusinessException extends RuntimeException {

    /**
     * 无参构造（构造 = Constructor = 创建对象时调用的方法）
     *
     * 语法：public ClassName() { super(); }
     *   super() = 调父类（RuntimeException）的无参构造，把对象初始化交给父类
     *
     * 一般不用，留个口子给极端场景（如只需抛异常不需要消息）
     */
    public BusinessException() {
        super();
    }

    /**
     * 最常用的：传错误消息
     *
     * 语法：super(message) = 把消息字符串传给父类 RuntimeException 保管，
     *   后续调 getMessage() 能拿回来
     *
     * 例：throw new BusinessException("该车次已停运，无法购票");
     *
     * @param message  错误消息字符串（message = 消息），描述为什么业务走不通
     */
    public BusinessException(String message) {
        super(message);
    }

    /**
     * 错误消息 + 原始异常（包一层继续往上抛）
     *
     * 语法：super(message, cause) = 消息和原因一起给父类
     *
     * 什么时候用？
     *   底层抛了一个异常（如 SQLException），但你不希望上层直接接触数据库异常，
     *   就用 BusinessException 把它包起来，加上业务语义再往上抛。
     *
     * 例：
     *   try { ... } catch (SQLException e) {
     *       throw new BusinessException("扣减库存失败", e);  // e 是 cause，调 getCause() 能拿回来
     *   }
     *
     * @param message  业务错误消息
     * @param cause    原始异常（cause = 原因），调 getCause() 能拿回来追根溯源
     */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * 只包原始异常，不写新消息
     *
     * 语法：super(cause) = 只把原始异常传给父类，消息用原始异常的 getMessage()
     *
     * @param cause  原始异常（cause = 原因/起因），如 new BusinessException(sqlException)
     */
    public BusinessException(Throwable cause) {
        super(cause);
    }

    /**
     * 全参构造（一般不调，留口子给极端场景）
     *
     * 语法：protected = 受保护的访问权限，只有本类、子类、同包下能调，外部不能调
     *
     * @param message            错误消息
     * @param cause              原始异常
     * @param enableSuppression  是否启用异常抑制（enable = 启用，Suppression = 抑制）
     *                           try-with-resources 场景用，正常业务代码不用管
     * @param writableStackTrace 是否写调用栈（writable = 可写的，StackTrace = 调用栈）
     *                           关掉省性能，但定位 bug 会变难，一般保持 true
     */
    protected BusinessException(String message, Throwable cause,
                                boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }

}
