package com.xiaohongshu.auth.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.xiaohongshu.auth.service.AuthRateLimiter;
import com.xiaohongshu.auth.service.AuthRateLimiter.RateLimitException;

@Service
@RefreshScope
public class AuthRateLimiterImpl implements AuthRateLimiter {
    // Count every attempt before processing, including successful ones, to bound concurrent requests.
    private static final DefaultRedisScript<Long> RESERVE = new DefaultRedisScript<>(
        "for i=1,2 do local n=tonumber(redis.call('get', KEYS[i]) or '0'); " +
        "if n >= tonumber(ARGV[i]) then return 0 end end; " +
        "for i=1,2 do local n=redis.call('incr', KEYS[i]); " +
        "if n == 1 then redis.call('expire', KEYS[i], ARGV[i+2]) end end; return 1", Long.class);
    private final StringRedisTemplate redis;
    private final String prefix;
    private final Limits send;
    private final Limits code;
    private final Limits password;

    public AuthRateLimiterImpl(StringRedisTemplate redis, @Value("${auth.rate-limit.prefix:auth:rate-limit}") String prefix, Environment environment) {
        this.redis = redis;
        this.prefix = prefix;
        this.send = limits(environment, "send", 1, environment.getProperty("rate-limit.api.limit", Integer.class, 30), 10, 3600);
        this.code = limits(environment, "code", 5, 30, 900, 900);
        this.password = limits(environment, "password", 5, 30, 900, 900);
    }

    private record Limits(int phoneMax, int ipMax, int phoneSeconds, int ipSeconds) {}

    private static Limits limits(Environment env, String kind, int phoneMax, int ipMax, int phoneSeconds, int ipSeconds) {
        String key = "auth.rate-limit." + kind + ".";
        int p = env.getProperty(key + "phone-max", Integer.class, phoneMax);
        int i = env.getProperty(key + "ip-max", Integer.class, ipMax);
        int ps = env.getProperty(key + "phone-seconds", Integer.class, phoneSeconds);
        int is = env.getProperty(key + "ip-seconds", Integer.class, ipSeconds);
        if (p <= 0 || i <= 0 || ps <= 0 || is <= 0) throw new IllegalArgumentException("Rate limits and windows must be positive: " + key);
        return new Limits(p, i, ps, is);
    }

    @Override
    public void checkSend(String phone) { reserve("send", phone, send); }
    @Override
    public void checkCode(String phone) { reserve("code", phone, code); }
    @Override
    public void checkPassword(String phone) { reserve("password", phone, password); }

    private void reserve(String kind, String phone, Limits limits) {
        var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) throw new IllegalStateException("HTTP request required for rate limiting");
        // Never trust client-provided forwarding headers; configure a trusted proxy before rewriting remoteAddr.
        String ip = attributes.getRequest().getRemoteAddr();
        Long result = redis.execute(RESERVE, List.of(prefix + ":" + kind + ":phone:" + phone,
                prefix + ":" + kind + ":ip:" + ip),
                Integer.toString(limits.phoneMax()), Integer.toString(limits.ipMax()), Integer.toString(limits.phoneSeconds()), Integer.toString(limits.ipSeconds()));
        if (result == null) throw new IllegalStateException("Rate-limit reservation failed");
        if (result == 0) throw new RateLimitException();
    }

}
