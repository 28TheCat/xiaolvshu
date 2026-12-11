package com.xiaohongshu.auth;

import com.xiaohongshu.auth.filter.HeaderUserId2ContextFilter;
import com.xiaohongshu.auth.filter.LoginUserContextHolder;
import com.xiaohongshu.common.UserContext;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class HeaderUserId2ContextFilterTest {
    private final HeaderUserId2ContextFilter filter = new HeaderUserId2ContextFilter();

    @Test
    void exposesHeaderAndCleansUpAfterFailure() {
        var request = new MockHttpServletRequest();
        request.addHeader("userId", "123");
        assertThrows(ServletException.class, () -> filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> {
                    assertEquals(123L, LoginUserContextHolder.getUserId());
                    assertEquals(123L, UserContext.requireUserId());
                    throw new ServletException("failure");
                }));
        assertNull(LoginUserContextHolder.getUserId());
        assertNull(UserContext.getUserId());
        LoginUserContextHolder.remove();
    }

    @Test
    void passesRequestsWithoutUserId() throws Exception {
        UserContext.setUserId(42L);
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(),
                (req, res) -> {
                    assertNull(LoginUserContextHolder.getUserId());
                    assertNull(UserContext.getUserId());
                });
        assertNull(LoginUserContextHolder.getUserId());
        assertNull(UserContext.getUserId());
        LoginUserContextHolder.remove();
    }
}
