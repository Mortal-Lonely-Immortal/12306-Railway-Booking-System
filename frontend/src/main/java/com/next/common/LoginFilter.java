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
import java.util.Arrays;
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

    /**
     * 不需要登录就能访问的公开 URL（白名单 = Whitelist）
     *
     * 登录、注册、首页、车站列表等接口如果被拦截，用户连登录都没法登录，
     * 所以这些路径直接放行，不检查 session。
     */
    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
        "/",
        "/login.json",
        "/register.json",
        "/logout.json",
        "/stationList.json",
        "/stationTree.json",
        "/info.json",
        "/verifyStatus.json"
    ));

    /**
     * 初始化（Init = Initialize = 初始化）：过滤器对象创建时调一次
     *
     * FilterConfig 参数：能拿到 web.xml 里配的 <init-param> 参数，本项目不配，所以空着
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // 本项目不需要初始化逻辑
    }

    /**
     * 销毁（Destroy = 销毁）：容器关闭、过滤器从内存卸载时调一次
     */
    @Override
    public void destroy() {
        // 本项目不需要清理逻辑
    }

    /**
     * 过滤器核心——每次请求都执行（Do = 执行，Filter = 过滤/检查）
     *
     * 三个参数说明：
     *   servletRequest  = 通用请求对象，需要强转成 HttpServletRequest 才能调 getSession()
     *   servletResponse = 通用响应对象，需要强转成 HttpServletResponse 才能调 getWriter()
     *   filterChain     = 过滤器链，chain.doFilter() = 放行交给下一个过滤器或最终到达 Controller
     *
     * 强转（强制类型转换 = Cast）：(HttpServletRequest) servletRequest
     *   因为 Filter 接口是通用的（不只服务于 HTTP），参数类型是通用 ServletRequest。
     *   但我们是 Web 项目，实际运行时传进来的就是 HttpServletRequest，所以安全强转。
     *
     * @throws IOException       response.getWriter() 写 JSON 可能抛
     * @throws ServletException  chain.doFilter() 后续处理可能抛
     */
    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {

        // ① 强转——运行时传进来的实际上是 HTTP 类型，安全
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        // ② 白名单路径直接放行——不需要登录
        String path = request.getRequestURI();
        // request.getContextPath() → 上下文路径，如 /frontend（本项目为空字符串）
        // 去掉上下文前缀后匹配白名单
        String pathWithoutContext = path.substring(request.getContextPath().length());
        if (PUBLIC_PATHS.contains(pathWithoutContext)) {
            filterChain.doFilter(servletRequest, servletResponse);
            return;
        }

        // ③ 从 session 取当前登录用户（白名单已放行，走到这里的一定是需要登录的请求）
        // request.getSession() → 获取当前会话（session = 会话，一次登录期间有效）
        // getAttribute("user") → 拿 session 里存的名为 "user" 的对象
        // (TrainUser) → 强转成 TrainUser 类型
        TrainUser trainUser = (TrainUser) request.getSession().getAttribute("user");

        // ③ 未登录 → 拦截，直接写 JSON 报错回去，不继续往下走
        if (trainUser == null) {
            // ErrorCode.USER_NOT_LOGIN.getId()   = 2
            // ErrorCode.USER_NOT_LOGIN.getDesc() = "用户未登录"
            JsonData jsonData = JsonData.fail(ErrorCode.USER_NOT_LOGIN.getId(),
                                              ErrorCode.USER_NOT_LOGIN.getDesc());

            // setContentType：告诉浏览器"我返回的是 JSON，用 UTF-8 解码"，防止中文乱码
            response.setContentType("application/json;charset=UTF-8");

            // response.getWriter().print(字符串)：把 JSON 字符串写入响应体
            // JsonMapper.obj2String(jsonData)：把 JsonData 对象转成 {"ret":false,"code":2,"msg":"用户未登录"}
            response.getWriter().print(JsonMapper.obj2String(jsonData));
            return;   // 直接返回，不调 chain.doFilter()——Controller 不会被执行
        }

        // ④ 已登录 → 把用户绑到当前线程，请求处理完自动清理
        try {
            RequestHolder.add(trainUser);
            // ⑤ 放行——交给下一个过滤器（或最终到达 Controller）
            filterChain.doFilter(servletRequest, servletResponse);
        } finally {
            // 不管成功还是异常，请求结束时一定清理 ThreadLocal，防止内存泄漏
            RequestHolder.remove();
        }
    }
}
