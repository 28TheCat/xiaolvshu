package com.xiaohongshu.auth.sms.impl;

import java.util.Collections;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.xiaohongshu.auth.sms.AsyncSmsDispatchService;
import com.xiaohongshu.auth.sms.SmsSender;

/** 在专用线程池中发送短信，并在发送失败时清理对应验证码。 */
@Service
public class AsyncSmsDispatchServiceImpl implements AsyncSmsDispatchService {
    private static final Logger log = LoggerFactory.getLogger(AsyncSmsDispatchServiceImpl.class);
    private static final DefaultRedisScript<Long> DELETE_IF_MATCHES = new DefaultRedisScript<>(
        "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final SmsSender sender;
    private final StringRedisTemplate redis;

    public AsyncSmsDispatchServiceImpl(SmsSender sender, StringRedisTemplate redis) {
        this.sender = sender;
        this.redis = redis;
    }

    @Override
    public boolean isAvailable() {
        return sender.isAvailable();
    }

    @Async("smsExecutor")
    @Override
    public void send(String phone, String code, String verificationCodeKey) {
        try {
            sender.sendVerificationCode(phone, code);
        } catch (RuntimeException ex) {
            try {
                redis.execute(DELETE_IF_MATCHES, Collections.singletonList(verificationCodeKey), code);
            } catch (RuntimeException cleanup) {
                ex.addSuppressed(cleanup);
            }
            log.error("SMS delivery failed for phone ending {}", phone.substring(phone.length() - 4), ex);
        }
    }
}
