package com.xiaohongshu.auth.service;

/** 认证接口的请求限流服务。 */
public interface AuthRateLimiter {
    void checkSend(String phone);

    void checkCode(String phone);

    void checkPassword(String phone);

    class RateLimitException extends RuntimeException {}
}
