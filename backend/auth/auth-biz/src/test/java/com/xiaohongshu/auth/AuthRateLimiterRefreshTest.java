package com.xiaohongshu.auth;

import com.xiaohongshu.auth.service.AuthRateLimiter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthRateLimiterRefreshTest {
    @Test
    void refreshRecreatesLimiterWithUpdatedPrefix() {
        var redis = mock(StringRedisTemplate.class);
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(1L);
        try (var context = new AnnotationConfigApplicationContext()) {
            var values = new java.util.HashMap<String, Object>(Map.of("auth.rate-limit.prefix", "before"));
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", values));
            context.registerBean(RefreshScope.class);
            context.registerBean(StringRedisTemplate.class, () -> redis);
            context.register(com.xiaohongshu.auth.service.impl.AuthRateLimiterImpl.class);
            context.refresh();
            var request = new MockHttpServletRequest();
            request.setRemoteAddr("127.0.0.1");
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            try {
                var limiter = context.getBean(AuthRateLimiter.class);
                limiter.checkSend("123");
                verify(redis).execute(any(RedisScript.class), eq(List.of("before:send:phone:123", "before:send:ip:127.0.0.1")), eq("1"), eq("30"), eq("10"), eq("3600"));
                values.put("auth.rate-limit.prefix", "after");
                values.put("auth.rate-limit.send.ip-max", "25");
                context.getBean(RefreshScope.class).refreshAll();
                limiter.checkSend("123");
                verify(redis).execute(any(RedisScript.class), eq(List.of("before:send:phone:123", "before:send:ip:127.0.0.1")), any(Object[].class));
                verify(redis).execute(any(RedisScript.class), eq(List.of("after:send:phone:123", "after:send:ip:127.0.0.1")), eq("1"), eq("25"), eq("10"), eq("3600"));
            } finally {
                RequestContextHolder.resetRequestAttributes();
            }
        }
    }
}

