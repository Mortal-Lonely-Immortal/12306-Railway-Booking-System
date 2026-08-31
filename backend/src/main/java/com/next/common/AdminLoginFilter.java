package com.next.common;

import com.next.model.SysUser;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@WebFilter(urlPatterns = "/*")
public class AdminLoginFilter implements Filter {

    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
        "/login.page", "/mockLogin.page", "/logout.page",
        "/js/", "/css/", "/images/"
    ));

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty()) {
            path = path.substring(contextPath.length());
        }

        // public paths
        for (String pub : PUBLIC_PATHS) {
            if (path.equals(pub) || path.startsWith(pub)) {
                chain.doFilter(request, response);
                return;
            }
        }

        SysUser user = (SysUser) request.getSession().getAttribute("user");
        if (user == null) {
            // 浏览器页面请求 → 重定向到登录页；API 请求 → 返回 JSON 报错
            if (path.endsWith(".page") || path.equals("/")) {
                response.sendRedirect("/login.page");
            } else {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"ret\":false,\"code\":2,\"msg\":\"请先登录\"}");
            }
            return;
        }

        if (user.getRole() == null || user.getRole() != 1) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"ret\":false,\"code\":3,\"msg\":\"无管理员权限\"}");
            return;
        }

        chain.doFilter(request, response);
    }
}
