package com.xiaohongshu.comment.constant;

/** 评论计数缓存键与 Hash 字段。 */
public final class RedisKeyConstants {

    private static final String COUNT_COMMENT_KEY_PREFIX = "count:comment:";

    public static final String FIELD_CHILD_COMMENT_TOTAL = "childCommentTotal";
    public static final String FIELD_LIKE_TOTAL = "likeTotal";

    private RedisKeyConstants() {
    }

    public static String buildCountCommentKey(Long commentId) {
        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("commentId 必须为正数");
        }
        return COUNT_COMMENT_KEY_PREFIX + commentId;
    }
}
