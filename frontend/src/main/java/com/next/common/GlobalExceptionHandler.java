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
     * 处理受检异常（Exception = 所有异常的老祖宗）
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
