package com.chasetj36.gradekeeper.filter;

import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.SessionUser;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 登录与改密拦截。
 *
 * <p>两类响应要分开处理：
 * <ul>
 *   <li>接口请求（/api 开头）返回 401/403 的 JSON，前端 fetch 才认得；</li>
 *   <li>页面请求直接 302 跳转，浏览器地址栏跟着变。</li>
 * </ul>
 * 若对接口也发 302，fetch 会拿到一坨 HTML，前端解析 JSON 时报错，
 * 排查起来会误以为是跨域问题。
 */
@WebFilter(filterName = "authFilter", urlPatterns = "/*")
public class AuthFilter implements Filter {

    /** 首次登录必须改口令时，仍允许访问的路径（BR16） */
    private static final String[] PWD_CHANGE_ALLOWED = {
            "/account.html", "/api/me", "/api/password", "/api/session"
    };

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.isEmpty()) {
            path = "/";
        }

        // 静态资源、连通性自检、登录接口本身，不需要登录态
        if (isAlwaysOpen(path)) {
            chain.doFilter(request, response);
            return;
        }

        SessionUser user = SessionUser.current(req);

        // 根路径与登录页：已登录的人不该再看到登录表单，按角色送回各自首页
        if (isEntry(path)) {
            if (user != null) {
                redirect(resp, req.getContextPath() + homeOf(user));
            } else {
                chain.doFilter(request, response);
            }
            return;
        }

        if (user == null) {
            denyNotLoggedIn(req, resp, path);
            return;
        }

        if (user.isMustChangePwd() && !isAllowedWhenMustChange(path)) {
            if (isApi(path)) {
                JsonUtil.write(resp, HttpServletResponse.SC_FORBIDDEN,
                        ApiResult.fail("PWD_CHANGE_REQUIRED", "首次登录须先修改初始口令"));
            } else {
                redirect(resp, req.getContextPath() + "/account.html");
            }
            return;
        }

        boolean registrarApi = path.startsWith("/api/registrar/");
        if (user.isRegistrar() && !registrarApi && !"/registrar.html".equals(path)
                && !"/account.html".equals(path) && !isAllowedWhenMustChange(path)) {
            if (isApi(path)) JsonUtil.write(resp, HttpServletResponse.SC_FORBIDDEN, ApiResult.fail("该接口仅师生可用"));
            else redirect(resp, req.getContextPath() + homeOf(user));
            return;
        }
        if (!user.isRegistrar() && "/registrar.html".equals(path)) {
            redirect(resp, req.getContextPath() + homeOf(user));
            return;
        }

        // Keep bookmarks and old links working for both roles.
        if ("/communication.html".equals(path) || "/profile-requests.html".equals(path)) {
            String course = req.getParameter("course");
            String tab = "/profile-requests.html".equals(path) ? "corrections" : course == null ? "all" : "reviews";
            String target = req.getContextPath() + "/affairs.html?tab=" + tab;
            if (course != null) target += "&course=" + java.net.URLEncoder.encode(course, "UTF-8");
            redirect(resp, target);
            return;
        }

        chain.doFilter(request, response);
    }

    private void denyNotLoggedIn(HttpServletRequest req, HttpServletResponse resp, String path)
            throws IOException {
        if (isApi(path)) {
            JsonUtil.write(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    ApiResult.fail("UNAUTHORIZED", "尚未登录或登录已过期，请重新登录"));
        } else {
            redirect(resp, req.getContextPath() + "/index.html");
        }
    }

    private static void redirect(HttpServletResponse resp, String location) throws IOException {
        // 用 302 而非 forward：地址栏要跟着变，否则刷新会重复提交
        resp.sendRedirect(location);
    }

    /**
     * 登录后各角色的落地页。
     */
    public static String homeOf(SessionUser user) {
        if (user.isRegistrar()) return "/registrar.html";
        return user.isTeacher() ? "/dashboard.html" : "/my-grades.html";
    }

    private static boolean isApi(String path) {
        return path.startsWith("/api/");
    }

    private static boolean isAlwaysOpen(String path) {
        return path.startsWith("/assets/")
                || path.equals("/favicon.ico")
                || path.equals("/api/ping")
                || path.equals("/api/session");
    }

    private static boolean isEntry(String path) {
        return path.equals("/") || path.equals("/index.html");
    }

    private static boolean isAllowedWhenMustChange(String path) {
        for (String allowed : PWD_CHANGE_ALLOWED) {
            if (allowed.equals(path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }
}
