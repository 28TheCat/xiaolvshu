package com.xiaohongshu.auth;

import com.xiaohongshu.auth.filter.UserContextCleanupFilter;
import com.xiaohongshu.common.UserContext;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link UserContextCleanupFilter} 单元测试。
 * <p>验证请求线程中 ThreadLocal 用户上下文的隔离与清理逻辑，防止线程复用导致身份串号。</p>
 */
class UserContextFilterTest {
    /** 待测试的用户上下文清理过滤器实例 */
    private final UserContextCleanupFilter filter = new UserContextCleanupFilter();

    /**
     * 测试过滤器在请求前后均能清理残留的 ThreadLocal 用户上下文。
     * <p>预期结果：请求前残留的 userId 被清除，请求内设置的值在请求结束及后续请求中均不可见。</p>
     *
     * @throws Exception 过滤器执行异常
     */
    @Test
    void clearsStaleContextBeforeAndAfterRequests() throws Exception {
        // 模拟线程池复用时残留的脏用户上下文
        UserContext.setUserId(42);
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) -> {
            // 进入业务链前必须已清空脏数据
            assertNull(UserContext.getUserId());
            UserContext.setUserId(123);
            assertEquals(123L, UserContext.requireUserId());
        });
        // 请求完成后必须清理当前线程上下文
        assertNull(UserContext.getUserId());
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) ->
                assertNull(UserContext.getUserId()));
    }

    /**
     * 测试业务处理抛出异常时过滤器仍能兜底清理用户上下文。
     * <p>预期结果：异常正常向外抛出，且线程中不会遗留请求期间写入的 userId。</p>
     */
    @Test
    void clearsContextWhenRequestFails() {
        assertThrows(ServletException.class, () -> filter.doFilter(new MockHttpServletRequest(),
                new MockHttpServletResponse(), (req, res) -> {
                    UserContext.setUserId(123);
                    throw new ServletException("failure");
                }));
        // 即使发生 ServletException，finally 块也应确保 ThreadLocal 被清空
        assertNull(UserContext.getUserId());
    }
}
