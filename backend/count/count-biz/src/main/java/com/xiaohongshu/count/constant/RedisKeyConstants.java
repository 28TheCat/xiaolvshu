package com.xiaohongshu.count.constant;

/** Redis keys and hash fields for per-user counters. */
public final class RedisKeyConstants {

    private static final String COUNT_USER_KEY_PREFIX = "count:user:";

    public static final String FIELD_FOLLOWING_TOTAL = "followingTotal";
    public static final String FIELD_FANS_TOTAL = "fansTotal";
    private static final String RELATION_EVENT_FIELD_PREFIX = "_follow_event:";

    private RedisKeyConstants() {
    }

    public static String buildCountUserKey(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId 必须为正数");
        }
        return COUNT_USER_KEY_PREFIX + userId;
    }

    public static String buildRelationEventField(Long otherUserId) {
        if (otherUserId == null || otherUserId <= 0) {
            throw new IllegalArgumentException("关联用户 ID 必须为正数");
        }
        return RELATION_EVENT_FIELD_PREFIX + otherUserId;
    }
}
