package com.xiaohongshu.comment.constant;

/** 评论计数缓存键与 Hash 字段。 */
public final class RedisKeyConstants {

    private static final String COUNT_COMMENT_KEY_PREFIX = "count:comment:";
    private static final String NOTE_COMMENT_TOTAL_KEY_PREFIX = "count:note:";
    private static final String COMMENT_LIST_KEY_PREFIX = "comment:list:";
    private static final String COMMENT_DETAIL_KEY_PREFIX = "comment:detail:";
    private static final String CHILD_COMMENT_LIST_KEY_PREFIX = "comment:reply:list:";
    private static final String CHILD_COMMENT_DETAIL_KEY_PREFIX = "comment:reply:detail:";
    private static final String USER_COMMENT_LIKE_KEY_PREFIX = "comment:like:user:";
    private static final String USER_COMMENT_LIKE_BLOOM_KEY_PREFIX = "bloom:user:comment:like:";
    private static final String USER_COMMENT_LIKE_LOADED_PREFIX = "comment:like:user:loaded:";
    private static final String USER_COMMENT_LIKE_LOAD_LOCK_PREFIX = "comment:like:user:load-lock:";
    public static final String COMMENT_LIKE_OUTBOX_KEY = "comment:like:outbox";
    public static final String COMMENT_LIKE_OUTBOX_SEQUENCE_KEY = "comment:like:outbox:sequence";

    public static final String FIELD_CHILD_COMMENT_TOTAL = "childCommentTotal";
    public static final String FIELD_COMMENT_TOTAL = "commentTotal";
    public static final String FIELD_LIKE_TOTAL = "likeTotal";

    private RedisKeyConstants() {
    }

    /** 构建评论计数缓存键。 */
    public static String buildCountCommentKey(Long commentId) {
        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("commentId 必须为正数");
        }
        return COUNT_COMMENT_KEY_PREFIX + commentId;
    }

    /** 构建笔记评论总数缓存键。 */
    public static String buildNoteCommentTotalKey(Long noteId) {
        return NOTE_COMMENT_TOTAL_KEY_PREFIX + noteId;
    }

    /** 构建笔记一级评论列表缓存键。 */
    public static String buildCommentListKey(Long noteId) {
        return COMMENT_LIST_KEY_PREFIX + noteId;
    }

    /** 构建一级评论详情缓存键。 */
    public static String buildCommentDetailKey(Long commentId) {
        return COMMENT_DETAIL_KEY_PREFIX + commentId;
    }

    /** 构建二级评论列表缓存键。 */
    public static String buildChildCommentListKey(Long parentId) {
        return CHILD_COMMENT_LIST_KEY_PREFIX + parentId;
    }

    /** 构建二级评论详情缓存键。 */
    public static String buildChildCommentDetailKey(Long commentId) {
        return CHILD_COMMENT_DETAIL_KEY_PREFIX + commentId;
    }

    /** 构建用户评论点赞集合缓存键。 */
    public static String buildUserCommentLikeKey(Long userId) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("userId 必须为正数");
        return USER_COMMENT_LIKE_KEY_PREFIX + userId;
    }

    /** 构建用户评论点赞布隆过滤器缓存键。 */
    public static String buildBloomUserCommentLikeKey(Long userId) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("userId 必须为正数");
        return USER_COMMENT_LIKE_BLOOM_KEY_PREFIX + userId;
    }

    /** 构建用户评论点赞加载完成标记缓存键。 */
    public static String buildUserCommentLikeLoadedKey(Long userId) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("userId 必须为正数");
        return USER_COMMENT_LIKE_LOADED_PREFIX + userId;
    }

    /** 构建用户评论点赞加载分布式锁缓存键。 */
    public static String buildUserCommentLikeLoadLockKey(Long userId) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("userId 必须为正数");
        return USER_COMMENT_LIKE_LOAD_LOCK_PREFIX + userId;
    }

}
