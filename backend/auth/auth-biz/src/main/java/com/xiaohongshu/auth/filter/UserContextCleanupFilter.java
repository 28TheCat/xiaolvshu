package com.xiaohongshu.auth.filter;

import com.xiaohongshu.common.UserContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 通用用户上下文清理过滤器。
 * <p>
 * 以最高优先级（{@link Ordered#HIGHEST_PRECEDENCE}）在请求链最外层执行，
 * 确保每次请求进入前和结束后均清理 {@link UserContext}，避免残留上下文污染复用线程。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserContextCleanupFilter extends OncePerRequestFilter {
    /**
     * 在请求处理前后执行 {@link UserContext} 清理。
     *
     * @param request  HTTP 请求对象
     * @param response HTTP 响应对象
     * @param chain    过滤器链
     * @throws ServletException Servlet 处理异常
     * @throws IOException      I/O 异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // 进入下游过滤器前先清理，兜底清除复用线程可能残留的历史上下文
        UserContext.clear();
        try {
            chain.doFilter(request, response);
        } finally {
            // 请求完成后确保释放上下文资源
            UserContext.clear();
        }
    }
}
