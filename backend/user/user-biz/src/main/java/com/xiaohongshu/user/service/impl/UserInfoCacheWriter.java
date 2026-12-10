package com.xiaohongshu.user.service.impl;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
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
    public void cachePublicProfile(String xiaohongshuId, String json) {
        cache(RedisKeyConstants.buildUserProfileKey(xiaohongshuId), json,
                USER_INFO_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(3600)));
    }

    @Async("userInfoExecutor")
    public void cacheMissingPublicProfile(String xiaohongshuId) {
        cache(RedisKeyConstants.buildUserProfileKey(xiaohongshuId), "",
                NOT_FOUND_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(60)));
    }

    @Async("userInfoExecutor")
    public void cacheNotFound(long userId) {
        cache(userId, "", NOT_FOUND_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(60)));
    }

    @Async("userInfoExecutor")
    public void cacheUserInfo(long userId, String json) {
        cache(userId, json, USER_INFO_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(3600)));
    }

    @Async("userInfoExecutor")
    public void cacheUsers(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        try {
            redis.executePipelined((RedisCallback<Object>) connection -> {
                values.forEach((key, value) -> {
                    Duration ttl = value.isEmpty()
                            ? NOT_FOUND_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(60))
                            : USER_INFO_TTL_BASE.plusSeconds(ThreadLocalRandom.current().nextLong(3600));
                    connection.set(
                            redis.getStringSerializer().serialize(key),
                            redis.getStringSerializer().serialize(value),
                            Expiration.seconds(ttl.toSeconds()),
                            RedisStringCommands.SetOption.upsert());
                });
                return null;
            });
        } catch (RuntimeException ex) {
            LOG.warn("异步批量回填用户信息缓存失败，count={}", values.size(), ex);
        }
    }

    private void cache(long userId, String value, Duration ttl) {
        cache(RedisKeyConstants.buildUserInfoKey(userId), value, ttl);
    }

    private void cache(String key, String value, Duration ttl) {
        try {
            redis.opsForValue().set(key, value, ttl);
        } catch (RuntimeException ex) {
            LOG.warn("异步写入用户信息缓存失败，key={}", key, ex);
        }
    }
}
