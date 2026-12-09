package com.xiaohongshu.userrelation.constant;

import java.time.Duration;

/** 用户关系模块 Redis 键常量。 */
public final class RedisKeyConstants {

    private static final String FOLLOWING_LIST_KEY_PREFIX = "user-relation:following:";
    private static final String FOLLOWERS_LIST_KEY_PREFIX = "user-relation:followers:";
    public static final long RELATION_CACHE_TTL_SECONDS = Duration.ofDays(30).toSeconds();

    private RedisKeyConstants() {
    }

    /** 构建用户关注列表的完整 Redis 键。 */
    public static String buildFollowingListKey(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        return FOLLOWING_LIST_KEY_PREFIX + userId;
    }

    /** 构建用户粉丝列表的完整 Redis 键。 */
    public static String buildFollowersListKey(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        return FOLLOWERS_LIST_KEY_PREFIX + userId;
    }
}
