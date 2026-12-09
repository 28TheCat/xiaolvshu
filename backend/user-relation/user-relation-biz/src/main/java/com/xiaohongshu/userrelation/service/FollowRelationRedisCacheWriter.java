package com.xiaohongshu.userrelation.service;

import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/** 使用 Lua 原子维护关注与粉丝两个 Redis ZSet 索引。 */
@Component
public class FollowRelationRedisCacheWriter {

    private static final DefaultRedisScript<Long> ADD_FOLLOW_SCRIPT = createScript("lua/follow_cache_add.lua");
    private static final DefaultRedisScript<Long> REMOVE_FOLLOW_SCRIPT = createScript("lua/follow_cache_remove.lua");

    private final StringRedisTemplate redis;

    public FollowRelationRedisCacheWriter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void addFollow(String followerId, String followedId, long eventTime) {
        Long result = redis.execute(ADD_FOLLOW_SCRIPT,
                List.of(RedisKeyConstants.buildFollowingListKey(followerId),
                        RedisKeyConstants.buildFollowersListKey(followedId)),
                Long.toString(eventTime), followedId, followerId,
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        if (result == null) {
            throw new IllegalStateException("关注关系 Redis 缓存写入脚本未返回结果");
        }
    }

    public void removeFollow(String followerId, String followedId) {
        Long result = redis.execute(REMOVE_FOLLOW_SCRIPT,
                List.of(RedisKeyConstants.buildFollowingListKey(followerId),
                        RedisKeyConstants.buildFollowersListKey(followedId)),
                followedId, followerId);
        if (result == null) {
            throw new IllegalStateException("关注关系 Redis 缓存删除脚本未返回结果");
        }
    }

    private static DefaultRedisScript<Long> createScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(Long.class);
        return script;
    }
}
