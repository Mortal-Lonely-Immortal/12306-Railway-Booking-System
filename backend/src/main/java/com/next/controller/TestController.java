// package（包声明）：声明当前文件属于哪个包，controller 包专门放控制器类
package com.next.controller;

// JsonData（统一返回结果）：项目中所有接口统一返回的 JSON 格式类，封装 ret/code/msg/data 四个字段
import com.next.common.JsonData;
// @Controller（控制器注解）：Spring MVC 提供的注解，标记在类上，告诉 Spring "这个类是请求入口，负责接收 HTTP 请求"
import org.springframework.stereotype.Controller;
// @RequestMapping（请求映射注解）：把 URL 路径映射到具体方法，如 "/test" 映射到 test() 方法
import org.springframework.web.bind.annotation.RequestMapping;
// @ResponseBody（响应体注解）：标记方法返回的是 JSON 数据（而非页面模板），Spring 自动把返回值序列化成 JSON
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 测试控制器（Test = 测试，Controller = 控制器）
 *
 * Controller 是什么？
 *   浏览器/前端发 HTTP 请求 → Controller 接住请求 → 调 Service 处理业务 → 返回结果给前端
 *   Controller 只负责"接请求 + 返回结果"，不做业务逻辑，真正干活的是 Service
 *
 * Controller 的流程：
 *   浏览器输入 http://localhost:8080/test
 *     → Spring 根据 @RequestMapping("/test") 找到 test() 方法
 *     → 执行 test()，返回 JsonData.success()
 *     → @ResponseBody 把 JsonData 对象转成 JSON 字符串：{"ret":true,"code":0}
 *     → 浏览器收到 JSON 响应
 */
@Controller                           // @Controller：声明这个类是控制器 Bean，Spring 启动时扫描到 → 自动 new 放进容器
public class TestController {         // public class：public = 外部可访问，class = 定义一个类

    /**
     * 最简单的测试接口（接口 = 一个可供前端/浏览器访问的 URL 入口）
     *
     * 方法签名逐词解释：
     *   @RequestMapping → 注解：把 HTTP 请求路径 "/test" 映射到这个方法，GET/POST 都接受
     *   @ResponseBody   → 注解：返回值不跳页面，直接作为 JSON 响应体返回
     *   public          → 访问修饰符：谁都能调这个方法
     *   JsonData        → 返回值类型：返回统一封装的结果对象
     *   test            → 方法名（方法/变量名驼峰，首字母小写）
     *   ()              → 无参数：这个测试方法不需要任何传入数据
     *
     * 返回结果示例（浏览器看到的 JSON）：
     *   {"ret": true, "code": 0}        — 成功且无数据
     */
    @RequestMapping("/test")           // 把 URL 路径 "/test" 映射（绑定）到这个方法
    @ResponseBody                      // 返回 JSON 而不是页面
    public JsonData test() {           // 方法头：public + 返回值类型 + 方法名 + 参数列表
        return JsonData.success();     // 类名.静态方法名()：调 JsonData 的静态工厂方法，返回成功的空结果
    }                                  // 方法体结束大括号

}                                      // 类体结束大括号
