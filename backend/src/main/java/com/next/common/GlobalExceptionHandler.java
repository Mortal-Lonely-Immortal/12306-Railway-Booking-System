package com.next.common;

// BusinessException（业务异常）：自己写的异常，Service 层业务规则不通过时抛的
import com.next.exception.BusinessException;
// ParamException（参数异常）：自己写的异常，BeanValidator 校验参数不通过时抛的
import com.next.exception.ParamException;
// @Slf4j：Lombok 注解，编译时自动生成 log 对象，用来打印日志
import lombok.extern.slf4j.Slf4j;

// DataAccessException（数据访问异常）：Spring 对 JDBC/MyBatis/SQL 异常的封装，数据库挂了/超时/SQL语法错都归这里
import org.springframework.dao.DataAccessException;
// HttpMessageNotReadableException（消息不可读异常）：前端 POST 的 JSON body 格式不对（如少了引号、字段类型不匹配）
import org.springframework.http.converter.HttpMessageNotReadableException;
// @ControllerAdvice（控制器增强）：Spring 注解，拦截所有 Controller 抛出的异常，集中处理
import org.springframework.web.bind.annotation.ControllerAdvice;
// @ExceptionHandler（异常处理器）：Spring 注解，标记哪个方法处理哪种类型的异常
import org.springframework.web.bind.annotation.ExceptionHandler;
// @ResponseBody（响应体）：Spring 注解，方法的返回值直接写入 HTTP 响应体，转成 JSON 返回给前端
import org.springframework.web.bind.annotation.ResponseBody;
// MultipartException（文件上传异常）：文件上传时出错（如文件太大、格式不支持、网络断了）
import org.springframework.web.multipart.MultipartException;

/**
 * 全局异常处理器（Global = 全局，Exception = 异常，Handler = 处理器）
 *
 * 作用：所有 Controller 抛出的异常，不在各层单独 try/catch，统一在这里接住、
 *       打日志、包装成 JsonData 返回给前端。
 *
 * 好处：
 *   1. 不用在 Controller/Service 里到处写 try/catch
 *   2. 所有错误统一格式返回，前端处理简单
 *   3. 打日志集中一处，查问题不用翻很多文件
 *
 * 处理流程：
 *   Controller → Service → Mapper → 出错抛异常
 *       ↓ （沿途不 catch，自动往上飘）
 *   @ControllerAdvice 拦截
 *       ↓
 *   判断异常类型 → 打日志 → 包装成 JsonData.fail(...) → 返回给前端
 */
@ControllerAdvice    // 声明：我是一个全局异常拦截器，管所有 Controller 的异常
@Slf4j               // 自动生成 log
public class GlobalExceptionHandler {

    /**
     * 捕获 RuntimeException（运行时异常），以及它的子类 ParamException、BusinessException
     *
     * RuntimeException 是所有运行时异常的父类。
     * 这里先把它 catch 住，然后判断具体是哪种：
     *   - ParamException / BusinessException → 我们自己抛的，message 就是给用户看的提示，直接返回
     *   - 其他 RuntimeException（如 NullPointerException）→ 不把内部错误暴露出去，返回"系统异常"笼统提示
     *
     * @param ex  被拦截到的运行时异常
     * @return    JsonData.fail，前端根据返回的 msg 展示给用户
     */
    @ExceptionHandler(value = RuntimeException.class)   // 拦截所有 RuntimeException 及其子类
    @ResponseBody                                        // 返回 JSON 而不是 HTML 页面
    public JsonData exceptionHandler(RuntimeException ex) {
        log.error("unknown exception", ex);              // 先打日志，方便排查

        // instanceof（实例判断）：看这个异常是不是 ParamException 或 BusinessException 的实例
        if (ex instanceof ParamException || ex instanceof BusinessException) {
            // 我们自己写的异常，消息是可展示给用户的（如"当前页码不合法""余票不足"）
            return JsonData.fail(ex.getMessage());
        }
        // 其他未知异常，不暴露内部细节，返回笼统提示
        return JsonData.fail("系统异常，请稍后尝试");
    }
    /**
     * 处理数据库异常（DataAccessException = 数据访问异常）
     *
     * Spring 对 JDBC/MyBatis 所有 DB 异常的统一封装——连接超时、SQL 语法错、主键冲突都归这里。
     * 和"系统异常"区分开的目的：运维在日志里看到这个就知道是 DB 层的问题。
     *
     * @param ex  数据库异常
     * @return    JsonData.fail("数据服务异常")
     */
    @ExceptionHandler(value = DataAccessException.class)
    @ResponseBody
    public JsonData dataAccessExceptionHandler(DataAccessException ex) {
        log.error("数据库异常", ex);
        return JsonData.fail("数据服务异常，请稍后尝试");
    }

    /**
     * 处理请求体解析失败（HttpMessageNotReadable = HTTP 消息不可读）
     *
     * 前端 POST 的 JSON body 格式不对时触发——少引号、字段类型不匹配等。
     * 和 ParamException 的区别：ParamException 是参数值本身不合法（如 pageNo=-1），
     * 这个是 JSON 反序列化阶段就炸了，Controller 根本没收到请求。
     *
     * 用 log.warn 不用 log.error：前端传错格式不是系统故障。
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
     * 处理文件操作异常（MultipartException = 文件上传异常，IOException = IO 异常）
     *
     * 覆盖：文件超过大小限制、格式不支持、磁盘满、传输中断开连接等。
     *
     * @param ex  文件操作异常
     * @return    JsonData.fail("文件操作失败")
     */
    @ExceptionHandler(value = {MultipartException.class, java.io.IOException.class})
    @ResponseBody
    public JsonData ioExceptionHandler(Exception ex) {
        log.error("文件操作异常", ex);
        return JsonData.fail("文件操作失败，请稍后尝试");
    }


    /**
     * 捕获 Error（比 Exception 更严重的错误，如 JVM 内存溢出 OutOfMemoryError）
     *
     * Error 和 Exception 的区别：
     *   Exception → 异常，程序可以 try/catch 处理
     *   Error     → 错误，通常是 JVM 层面的严重问题（内存爆了、栈溢出了），程序通常无法处理
     *
     * 这里能做的最多就是打日志 + 给用户一个"请联系管理员"的提示，因为 Error 级别的错误
     * 程序本身已经很难恢复了。
     *
     * @param ex  被拦截到的 Error
     * @return    JsonData.fail，提示联系管理员
     */
    @ExceptionHandler(value = Error.class)               // 拦截所有 Error 及其子类
    @ResponseBody
    public JsonData errorHandler(Error ex) {
        log.error("unknown error", ex);
        return JsonData.fail("系统异常，请联系管理员");
    }

}
