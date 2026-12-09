package com.xiaohongshu.user.service.impl;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/** 异步写入用户信息缓存。 */
@Service
public class UserInfoCacheWriter {
    private static final Logger LOG = LoggerFactory.getLogger(UserInfoCacheWriter.class);
    private static final Duration NOT_FOUND_TTL_BASE = Duration.ofMinutes(1);
    private static final Duration USER_INFO_TTL_BASE = Duration.ofDays(1);

    private final StringRedisTemplate redis;

    public UserInfoCacheWriter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Async("userInfoExecutor")
    public void cacheNotFound(long userId) {
        cache(userId, "", NOT_FOUND_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(60)));
    }

    @Async("userInfoExecutor")
    public void cacheUserInfo(long userId, String json) {
        cache(userId, json, USER_INFO_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(3600)));
    }

    private void cache(long userId, String value, Duration ttl) {
        try {
            redis.opsForValue().set(RedisKeyConstants.buildUserInfoKey(userId), value, ttl);
        } catch (RuntimeException ex) {
            LOG.warn("异步写入用户信息缓存失败，userId={}", userId, ex);
        }
    }
}
