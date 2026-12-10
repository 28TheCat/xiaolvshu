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

    public boolean addFollow(String followerId, String followedId, long eventTime) {
        Long result = redis.execute(ADD_FOLLOW_SCRIPT,
                List.of(RedisKeyConstants.buildFollowingListKey(followerId),
                        RedisKeyConstants.buildFollowersListKey(followedId),
                        RedisKeyConstants.buildRelationEventKey(followerId, followedId)),
                Long.toString(eventTime), followedId, followerId,
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS),
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        if (result == null) {
            throw new IllegalStateException("关注关系 Redis 缓存写入脚本未返回结果");
        }
        return result == 1;
    }

    public boolean removeFollow(String followerId, String followedId, long eventTime) {
        Long result = redis.execute(REMOVE_FOLLOW_SCRIPT,
                List.of(RedisKeyConstants.buildFollowingListKey(followerId),
                        RedisKeyConstants.buildFollowersListKey(followedId),
                        RedisKeyConstants.buildRelationEventKey(followerId, followedId)),
                Long.toString(eventTime), followedId, followerId,
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        if (result == null) {
            throw new IllegalStateException("关注关系 Redis 缓存删除脚本未返回结果");
        }
        return result == 1;
    }

    /** 偶数次关注状态切换已回到原状态，只推进事件版本以拒绝迟到消息。 */
    public boolean advanceEventVersion(String followerId, String followedId, long eventTime, boolean followed) {
        Long result = redis.execute(ADVANCE_EVENT_VERSION_SCRIPT,
                List.of(RedisKeyConstants.buildRelationEventKey(followerId, followedId)),
                Long.toString(eventTime), followed ? "F" : "U",
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        if (result == null) {
            throw new IllegalStateException("关注关系 Redis 事件版本推进脚本未返回结果");
        }
        return result == 1;
    }

    private static DefaultRedisScript<Long> createScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(Long.class);
        return script;
    }

    private static final DefaultRedisScript<Long> ADVANCE_EVENT_VERSION_SCRIPT =
            createScript("lua/follow_event_version_advance.lua");
}
