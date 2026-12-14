package com.xiaohongshu.comment.config;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.constant.GlobalConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** The gateway replaces the userId header with the authenticated user's ID. */
@Component
public class CommentUserContextFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        UserContext.clear();
        try {
            String value = request.getHeader(GlobalConstants.USER_ID_HEADER);
            if (value != null) {
                try {
                    long id = Long.parseLong(value);
                    if (id > 0) UserContext.setUserId(id);
                } catch (NumberFormatException ignored) {
                    // Leave the request anonymous.
                }
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }
}
