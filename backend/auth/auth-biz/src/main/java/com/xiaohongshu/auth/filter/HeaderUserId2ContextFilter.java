package com.xiaohongshu.auth.filter;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.constant.GlobalConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 请求头用户 ID 透传过滤器。
 * <p>
 * 从网关或上游服务透传的请求头中提取用户 ID，并在当前请求处理线程内写入
 * {@link UserContext}；请求结束后在 {@code finally} 块中清理上下文，
 * 防止线程池复用导致内存泄漏或用户信息串扰。
 */
@Component
public class HeaderUserId2ContextFilter extends OncePerRequestFilter {
    /**
     * 解析请求头中的用户 ID 并绑定到登录用户上下文中。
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
        String userId = request.getHeader(GlobalConstants.USER_ID_HEADER);
        UserContext.clear();
        try {
            // 仅当请求头携带有效用户 ID 时才写入当前线程上下文
            if (StringUtils.hasText(userId)) {
                UserContext.setUserId(Long.parseLong(userId));
            }
            chain.doFilter(request, response);
        } finally {
            // 无论后续处理是否抛出异常，均清理 ThreadLocal 避免线程复用串号
            UserContext.clear();
        }
    }
}
