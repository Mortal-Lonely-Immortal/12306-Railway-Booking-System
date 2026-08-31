package com.next.common;

// TrainUser（用户模型）：common Maven 模块的共享实体，存登录用户的 id、用户名、手机号等
import com.next.model.TrainUser;
// JsonMapper（JSON 映射工具）：对象 ↔ JSON 字符串互转，登录拦截失败时把错误信息转成 JSON 写回前端
import com.next.util.JsonMapper;

// Filter（过滤器）：Servlet 规范定义的接口，请求到达 Controller 之前先经过它
import javax.servlet.Filter;
// FilterChain（过滤器链）：一串过滤器组成链条，chain.doFilter() = 当前过滤完了，交给下一个
import javax.servlet.FilterChain;
// FilterConfig（过滤器配置）：web.xml 或 @WebFilter 里配的初始化参数，如过滤哪些 URL
import javax.servlet.FilterConfig;
// ServletException（Servlet 异常）：doFilter 可能抛的受检异常
import javax.servlet.ServletException;
// ServletRequest（请求） / ServletResponse（响应）：filter 拿到的是通用类型，需要强转成 HttpServletRequest
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
// HttpServletRequest（HTTP 请求，带 session）/ HttpServletResponse（HTTP 响应）
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
// IOException（IO 异常）：response.getWriter() 写数据可能抛的受检异常
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

/**
 * 登录过滤器（Login = 登录，Filter = 过滤器）
 *
 * 干什么的？
 *   Controller 的方法被调用之前，先经过这个过滤器，
 *   检查 session 里有没有当前用户——有 → 放行，没有 → 直接返回 JSON 报错，不继续往下走。
 *   这样每个 Controller 不用自己写 if(user==null) 判断，过滤器一把拦。
 *
 * 完整流程（一次请求的生命周期）：
 *   浏览器请求 /admin/train/city/list.json
 *     → ① 经过 doFilter() 检查 session
 *         → 未登录 → 返回 {"ret":false,"code":2,"msg":"用户未登录"}，return 断掉，不调 Controller
 *         → 已登录 → 把用户存进 RequestHolder → chain.doFilter() 放行
 *     → ② Controller 执行（只有已登录才会走到这里）
 *     → ③ 返回 JSON 给浏览器
 *
 * 三个生命周期方法：
 *   init()    → 过滤器创建时调一次（初始化，本项目为空）
 *   doFilter()→ 每次请求都调（核心逻辑在这里）
 *   destroy() → 过滤器销毁时调一次（清理，本项目为空）
 */
@WebFilter(urlPatterns = "/*")
public class LoginFilter implements Filter {

    private static final String CSRF_TOKEN_ATTR = "csrfToken";
    private static final int CSRF_TOKEN_BYTES = 32;

    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
        "/",
        "/login.json",
        "/register.json",
        "/logout.json",
        "/stationList.json",
        "/stationTree.json",
        "/info.json",
        "/verifyStatus.json",
        "/csrf.json",
        "/rag/chat",
        "/rag/ingest",
        "/rag/documents",
        "/rag/graph/chat",
        "/rag/graph/rebuild",
        "/rag/graph/stats"
    ));

    private SecureRandom secureRandom;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        secureRandom = new SecureRandom();
    }

    @Override
    public void destroy() {
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String path = request.getRequestURI();
        String pathWithoutContext = path.substring(request.getContextPath().length());
        if (PUBLIC_PATHS.contains(pathWithoutContext)) {
            filterChain.doFilter(servletRequest, servletResponse);
            return;
        }

        TrainUser trainUser = (TrainUser) request.getSession().getAttribute("user");
        if (trainUser == null) {
            response.setContentType("application/json;charset=UTF-8");
            String json = JsonMapper.obj2String(
                JsonData.fail(ErrorCode.USER_NOT_LOGIN.getId(), ErrorCode.USER_NOT_LOGIN.getDesc()));
            response.getWriter().print(json);
            return;
        }

        // 确保 session 中有 CSRF token
        ensureCsrfToken(request);

        // POST/PUT/DELETE/PATCH 请求校验 X-CSRF-TOKEN 请求头
        String method = request.getMethod().toUpperCase();
        if ("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method) || "PATCH".equals(method)) {
            String sessionToken = (String) request.getSession().getAttribute(CSRF_TOKEN_ATTR);
            String headerToken = request.getHeader("X-CSRF-TOKEN");
            if (headerToken == null || !headerToken.equals(sessionToken)) {
                response.setContentType("application/json;charset=UTF-8");
                String json = JsonMapper.obj2String(
                    JsonData.fail(ErrorCode.CSRF_ERROR.getId(), ErrorCode.CSRF_ERROR.getDesc()));
                response.getWriter().print(json);
                return;
            }
        }

        try {
            RequestHolder.add(trainUser);
            filterChain.doFilter(servletRequest, servletResponse);
        } finally {
            RequestHolder.remove();
        }
    }

    private void ensureCsrfToken(HttpServletRequest request) {
        if (request.getSession().getAttribute(CSRF_TOKEN_ATTR) == null) {
            byte[] bytes = new byte[CSRF_TOKEN_BYTES];
            secureRandom.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            request.getSession().setAttribute(CSRF_TOKEN_ATTR, token);
        }
    }
}
