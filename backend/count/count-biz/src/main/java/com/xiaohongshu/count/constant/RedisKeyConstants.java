package com.xiaohongshu.count.constant;

/** Redis keys and hash fields for per-user counters. */
public final class RedisKeyConstants {

    private static final String COUNT_USER_KEY_PREFIX = "count:user:";
    private static final String NOTE_COMMENT_TOTAL_KEY_PREFIX = "count:note:";

    public static final String FIELD_FOLLOWING_TOTAL = "followingTotal";
    public static final String FIELD_FANS_TOTAL = "fansTotal";
    public static final String FIELD_COMMENT_TOTAL = "commentTotal";
    public static final String FIELD_COLLECT_TOTAL = "collectTotal";
    private static final String COUNT_COMMENT_KEY_PREFIX = "count:comment:";
    private static final String COMMENT_LIKE_STATE_KEY_PREFIX = "count:comment:like:state:";
    public static final String FIELD_CHILD_COMMENT_TOTAL = "childCommentTotal";
    public static final String FIELD_LIKE_TOTAL = "likeTotal";
    private static final String RELATION_EVENT_FIELD_PREFIX = "_follow_event:";

    private RedisKeyConstants() {
    }

    public static String buildCountUserKey(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId 必须为正数");
        }
        return COUNT_USER_KEY_PREFIX + userId;
    }

    public static String buildNoteCommentTotalKey(Long noteId) {
        if (noteId == null || noteId <= 0) {
            throw new IllegalArgumentException("noteId 必须为正数");
        }
        return NOTE_COMMENT_TOTAL_KEY_PREFIX + noteId;
    }

    public static String buildCountCommentKey(Long commentId) {
        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("commentId 必须为正数");
        }
        return COUNT_COMMENT_KEY_PREFIX + commentId;
    }

    public static String buildCommentLikeStateKey(Long commentId) {
        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("commentId 必须为正数");
        }
        return COMMENT_LIKE_STATE_KEY_PREFIX + commentId;
    }

    public static String buildRelationEventField(Long otherUserId) {
        if (otherUserId == null || otherUserId <= 0) {
            throw new IllegalArgumentException("关联用户 ID 必须为正数");
        }
        return RELATION_EVENT_FIELD_PREFIX + otherUserId;
    }
}
