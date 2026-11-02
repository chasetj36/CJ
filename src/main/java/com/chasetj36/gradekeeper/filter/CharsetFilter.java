package com.chasetj36.gradekeeper.filter;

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
 * 统一字符编码为 UTF-8。
 *
 * <p>必须排在所有业务过滤器之前执行：一旦某个过滤器或 Servlet 提前调用了
 * {@code getParameter}，请求体的解码方式就被锁定，之后再设编码不再生效。
 * 注解方式注册时，Tomcat 按扫描顺序装配，本类通过
 * {@code WEB-INF/web.xml} 中的 filter-mapping 顺序或 {@code @WebFilter}
 * 的类名排序保证靠前，当前项目只有它一个普通过滤器，因此不受影响。
 */
@WebFilter(filterName = "charsetFilter", urlPatterns = "/*")
public class CharsetFilter implements Filter {

    private static final String ENCODING = "UTF-8";

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding(ENCODING);
        response.setCharacterEncoding(ENCODING);
        disableStaticCache((HttpServletRequest) request, (HttpServletResponse) response);
        chain.doFilter(request, response);
    }

    /**
     * 让静态资源每次回源校验。
     *
     * <p>Tomcat 的默认 Servlet 只给 ETag 和 Last-Modified，不给 Cache-Control，
     * 浏览器于是按启发式规则（通常取距修改时间的 10%）直接吃本地副本。开发期改了
     * css/js 再刷新看到的还是旧文件，排查时极易误判成样式没写对或部署没生效。
     *
     * <p>这里只加校验标记而不是禁用缓存：文件没变时服务端回 304，流量几乎为零。
     * 正式发布要换成 max-age 长缓存，届时改成按版本号拼 URL 更合适。
     */
    private void disableStaticCache(HttpServletRequest request, HttpServletResponse response) {
        String uri = request.getRequestURI();
        if (uri.endsWith(".css") || uri.endsWith(".js")
                || uri.endsWith(".html") || uri.endsWith("/")) {
            response.setHeader("Cache-Control", "no-cache, must-revalidate");
        }
    }

    @Override
    public void destroy() {
        // 无资源释放
    }
}
