package com.next.controller;

import com.next.model.SysUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 后台管理控制器（Admin = 管理员，Controller = 控制器）
 *
 * 负责处理后台页面跳转，包括登录页、首页、登出、模拟登录等。
 * 方法通过 response.sendRedirect 做重定向，返回值只满足编译要求。
 */
@Controller                                                       // @Controller：声明为 Spring MVC 控制器，Spring 启动时扫描并注册
public class AdminController {

    /**
     * 根路径 → 判断是否已登录
     * 已登录→跳后台首页，未登录→跳登录页
     */
    @RequestMapping("/")                                         // @RequestMapping：把 URL 路径 "/" 映射到这个方法
    public String index(HttpServletRequest request, HttpServletResponse response) throws Exception {
        Object object = request.getSession().getAttribute("user"); // request.getSession() → 拿当前会话，.getAttribute("user") → 取登录用户
        if (object == null) {
            response.sendRedirect("/login.page");                 // 没登录 → 重定向到登录页
        } else {
            response.sendRedirect("/admin/index.page");           // 已登录 → 重定向到后台首页
        }
        return null;                                              // ★ 修复：方法声明返回 String，sendRedirect 不返回值，补 return null 满足编译
    }

    /**
     * 登录页
     */
    @GetMapping("/login.page")                                   // @GetMapping：只处理 GET 请求的映射，比 @RequestMapping 更精确
    public String login() {
        return "login";                                           // 返回视图名 "login" → Spring 解析为 /WEB-INF/views/login.jsp
    }

    /**
     * 登出
     * session.invalidate() 销毁当前会话，清除所有登录信息
     */
    @RequestMapping("/logout.page")
    public void logout(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        request.getSession().invalidate();                        // invalidate = 使失效 → 销毁 session，用户变未登录状态
        String path = "/login.page";                              // 登出后统一跳回登录页
        response.sendRedirect(path);                              // sendRedirect = 发送重定向 → 浏览器地址栏变为 /login.page
    }

    /**
     * 模拟登录（开发测试用，跳过真实用户名密码验证）
     * 手动 new + setter 构造用户对象（SysUser 没有 @Builder 注解，不能链式构造）
     */
    @RequestMapping("/mockLogin.page")
    public void mockLogin(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        SysUser sysUser = new SysUser();                          // ★ 修复：SysUser 没有 @Builder，改为手动 new + setter
        sysUser.setId(1);
        sysUser.setUsername("admin");
        sysUser.setRole(1);
        request.getSession().setAttribute("user", sysUser);       // setAttribute → 把用户对象放进 session，标记已登录
        response.sendRedirect("/admin/index.page");               // 模拟登录成功后跳转后台首页
    }

    /**
     * 后台首页
     */
    @RequestMapping("/admin/index.page")
    public ModelAndView index() {                                 // ModelAndView：同时封装视图名和数据，这是重载的 index() 方法（无参数版本）
        return new ModelAndView("admin");                         // "admin" → 视图名，解析为 /WEB-INF/views/admin.jsp
    }

    /**
     * 欢迎页
     */
    @GetMapping("/welcome.page")
    public String welcome() {
        return "welcome";                                         // 返回视图名 "welcome"
    }

}
