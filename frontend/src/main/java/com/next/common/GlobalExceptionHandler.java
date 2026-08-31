package com.next.common;

// BusinessException（业务异常）：自己写的异常类，业务逻辑卡住时抛（如库存不足、订单过期）
import com.next.exception.BusinessException;
// ParamException（参数异常）：自己写的异常类，参数校验不通过时抛（如 pageNo 传了负数）
import com.next.exception.ParamException;
// @Slf4j（日志门面注解）：Lombok 注解，给类注入一个 log 字段，自动生成 logger
import lombok.extern.slf4j.Slf4j;
// @ControllerAdvice（控制器增强）：Spring AOP 注解，全局拦截所有 Controller 抛出的异常
//   AOP = Aspect Oriented Programming（面向切面编程）——在方法执行的切面上横插一刀做通用处理
import org.springframework.web.bind.annotation.ControllerAdvice;
// @ExceptionHandler（异常处理器）：指定哪个方法处理哪种异常类型
import org.springframework.web.bind.annotation.ExceptionHandler;
// @ResponseBody（响应体）：返回值直接写入 HTTP 响应体，不经过视图解析器跳 JSP
import org.springframework.web.bind.annotation.ResponseBody;

// DataAccessException（数据访问异常）：Spring 对 JDBC/MyBatis/SQL 异常的封装，数据库挂了/超时/SQL语法错都归这里
import org.springframework.dao.DataAccessException;
// HttpMessageNotReadableException（消息不可读异常）：前端 POST 的 JSON body 格式不对（如少了引号、字段类型不匹配）
import org.springframework.http.converter.HttpMessageNotReadableException;
// MultipartException（文件上传异常）：文件上传时出错（如文件太大、格式不支持、网络断了）
import org.springframework.web.multipart.MultipartException;

/**
 * 全局异常处理器（Global = 全局的，Exception = 异常，Handler = 处理器）
 *
 * 干什么的？
 *   Controller 层抛出的异常不会直接炸到浏览器（默认 Tomcat 会返回一段 HTML 错误页），
 *   而是被这个类拦截，转成 JsonData 格式返回给前端——统一格式，前端好处理。
 *
 * 完整流程：
 *   Controller 调 Service → Service 抛 BusinessException("余票不足")
 *   → 异常往上冒泡，经过 Controller 没被 catch
 *   → DispatcherServlet 发现抛异常了 → 找 @ControllerAdvice（全局切面）
 *   → 找到匹配的 @ExceptionHandler 方法 → 调用 → 返回 JsonData.fail("余票不足")
 *   → 前端收到 {"ret":false, "code":1, "msg":"余票不足"}
 *
 * 为什么需要一个全局的异常处理器，而不是每个 Controller 自己 try/catch？
 *   每个方法都 try/catch 会重复 N 遍，而且 controller 代码臃肿。全局一个切面全部拦截，干净。
 */
@ControllerAdvice     // 声明这是一个全局控制器增强，拦截所有 @Controller / @RestController 的异常
@Slf4j                // 注入 log，异常打出日志方便运维排查
public class GlobalExceptionHandler {

    /**
     * 处理运行时异常（RuntimeException = 运行时异常，不强制 try/catch 的那种）
     *
     * @ExceptionHandler(value = RuntimeException.class) 语法：
     *   声明这个方法接管所有 RuntimeException（及其子类，如 ParamException、BusinessException、NullPointerException）的异常
     *
     * 分支逻辑（instanceof = 类型判断运算符，检查对象是不是某个类的实例）：
     *   ① ex 是 ParamException 或 BusinessException → 提取异常消息返回（这些是我们自己抛的，消息可读）
     *   ② 其他 RuntimeException（如 NullPointerException）→ 用"系统异常"兜底，不暴露内部细节给前端
     *
     * @param ex  运行时抛出的异常对象（ex = exception 缩写，Spring 自动传入）
     * @return    JsonData 格式的错误响应
     */
    @ExceptionHandler(value = RuntimeException.class)
    @ResponseBody                                        // 返回值直接写进响应体，不跳 JSP 页
    public JsonData runtimeExceptionHandler(RuntimeException ex) {
        // log.error（SLF4J 日志）：error 级别 = 最高优先级，运维告警级别
        // 第二个参数 ex = 把异常对象也传进去，日志里会打印完整堆栈（stack trace = 调用栈，能看到谁调用谁的链条）
        log.error("unknown exception", ex);

        // instanceof（类型判断运算符）：检查对象是否是某个类型（或子类型）的实例
        // ex instanceof ParamException = ex 是不是 ParamException 的实例？
        if (ex instanceof ParamException || ex instanceof BusinessException) {
            // 自己抛的异常 → 消息是给人看的，直接返回
            return JsonData.fail(ex.getMessage());
        }
        // 意料之外的异常（如 NullPointerException）→ 兜底消息，不向外暴露内部错误细节
        return JsonData.fail("系统异常，请稍后尝试");
    }

    /**
     * 处理数据库异常（DataAccessException = 数据访问异常）
     *
     * DataAccessException 是什么？
     *   Spring 对 JDBC/MyBatis/JPA 等所有数据库异常的统一封装。MySQL 连接超时、SQL 语法错、
     *   主键冲突、死锁……底层具体是哪个异常不重要，对调用方来说都是"数据库出问题了"。
     *   和"系统异常"区分开的目的是：运维在日志里看到这个就知道是 DB 层的事，不用排查应用代码。
     *
     * @param ex  数据库抛出的异常（Spring 自动传入）
     * @return    JsonData.fail("数据库异常")
     */
    @ExceptionHandler(value = DataAccessException.class)
    @ResponseBody
    public JsonData dataAccessExceptionHandler(DataAccessException ex) {
        log.error("数据库异常", ex);
        return JsonData.fail("数据库异常，请稍后尝试");
    }

    /**
     * 处理请求体解析失败（HttpMessageNotReadable = HTTP 消息不可读）
     *
     * 什么时候触发？
     *   前端 POST 的 JSON body 格式不对——比如少了引号、字段类型不匹配、
     *   传了一个 String 但后端期望 Integer。Spring 在反序列化阶段就失败了，
     *   还没到 Controller 方法体。
     *
     * 和 ParamException 的区别：
     *   ParamException → Controller 收到了请求，参数值本身不合法（如 pageNo=-1）
     *   HttpMessageNotReadableException → Controller 根本没收到请求，JSON 反序列化就炸了
     *
     * 用 log.warn 不用 log.error：这是前端传错格式，不是系统故障，不需要告警级别。
     *
     * @param ex  消息解析失败异常
     * @return    JsonData.fail("请求参数格式不正确")
     */
    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    @ResponseBody
    public JsonData httpMessageNotReadableExceptionHandler(HttpMessageNotReadableException ex) {
        log.warn("请求参数解析失败: {}", ex.getMessage());
        return JsonData.fail("请求参数格式不正确");
    }

    /**
     * 处理文件操作异常（MultipartException = 文件上传异常，IOException = 输入输出异常）
     *
     * 覆盖场景：
     *   MultipartException → 用户传的文件超过限制大小、格式不支持、请求不完整
     *   IOException        → 文件读写失败，如磁盘满、在传输中断开连接
     *
     * @param ex  文件操作异常（Exception 是 MultipartException 和 IOException 的共同父类）
     * @return    JsonData.fail("文件操作失败")
     */
    @ExceptionHandler(value = {MultipartException.class, java.io.IOException.class})
    @ResponseBody
    public JsonData ioExceptionHandler(Exception ex) {
        log.error("文件操作异常", ex);
        return JsonData.fail("文件操作失败，请稍后尝试");
    }

    /**
     * 处理受检异常（Exception = 所有异常的祖宗）
     *
     * @ExceptionHandler(value = Exception.class)：
     *   接管所有 Exception 及其子类。Spring 先匹配最具体的类型，RuntimeException 走上面那个方法，
     *   其他 Exception（如 IOException、SQLException）走这个方法。
     *
     * Spring 匹配规则：按继承树从具体到泛化。先看 RuntimeException handler，不匹配再找 Exception handler。
     *   类似 catch 块的顺序——catch(RuntimeException e) 写在 catch(Exception e) 前面，精的在前，粗的在后。
     *
     * @param ex  抛出的异常对象
     * @return    JsonData 兜底错误响应，code=1（系统错误）
     */
    @ExceptionHandler(value = Exception.class)
    @ResponseBody
    public JsonData exceptionHandler(Exception ex) {
        log.error("unknown exception", ex);
        // 非运行时异常（受检异常）→ 统一兜底消息
        return JsonData.fail("系统异常，请稍后尝试");
    }

}
