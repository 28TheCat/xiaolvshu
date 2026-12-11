package com.xiaohongshu.common.constant;

/** 全局 Redis 键常量。 */
public final class RedisKeyConstants {
    /** 小红书号生成器计数器键。 */
    public static final String XIAOHASHU_ID_GENERATOR_KEY = "xiaohashu.id.generator";

    /** 验证码键前缀。 */
    private static final String VERIFICATION_CODE_KEY_PREFIX = "verification_code:";

    /** 角色权限集合键前缀。 */
    public static final String ROLE_PERMISSIONS_KEY_PREFIX = "role:permissions:";

    /** 用户信息数据键前缀。 */
    private static final String USER_INFO_KEY_PREFIX = "user:info:";

    /** 用户公开主页资料缓存键前缀。 */
    private static final String USER_PROFILE_KEY_PREFIX = "user:profile:";

    /** 用户笔记点赞 ZSet 键前缀。 */
    private static final String USER_NOTE_LIKE_ZSET_KEY_PREFIX = "user:note:like:";
    /** 用户笔记点赞 64 位 Roaring Bitmap 键前缀。 */
    private static final String USER_NOTE_LIKE_RBITMAP_KEY_PREFIX = "rbitmap:user:note:like:";
    private static final String USER_NOTE_LIKE_LOADED_KEY_PREFIX = "user:note:like:loaded:";
    private static final String USER_NOTE_LIKE_LOAD_LOCK_KEY_PREFIX = "user:note:like:load-lock:";
    private static final String USER_NOTE_COLLECT_ZSET_KEY_PREFIX = "user:note:collect:";
    private static final String USER_NOTE_COLLECT_RBITMAP_KEY_PREFIX = "rbitmap:user:note:collect:";
    private static final String USER_NOTE_COLLECT_LOADED_KEY_PREFIX = "user:note:collect:loaded:";
    private static final String USER_NOTE_COLLECT_LOAD_LOCK_KEY_PREFIX = "user:note:collect:load-lock:";

    /** 点赞状态待发送 outbox，成员为事件 JSON，分数为严格递增的入队顺序。 */
    public static final String NOTE_UNLIKE_OUTBOX_KEY = "note:unlike:outbox";
    public static final String NOTE_LIKE_UNLIKE_OUTBOX_KEY = NOTE_UNLIKE_OUTBOX_KEY;
    /** Monotonic enqueue-order score for the like/unlike outbox. */
    public static final String NOTE_LIKE_UNLIKE_OUTBOX_SEQUENCE_KEY = "note:unlike:outbox:sequence";
    private static final String NOTE_LIKE_DB_SEQUENCE_KEY_PREFIX = "note:like:db:sequence:";
    private static final String NOTE_COLLECT_DB_SEQUENCE_KEY_PREFIX = "note:collect:db:sequence:";

    public static String buildNoteCollectDbSequenceKey(long noteId, long userId) {
        return NOTE_COLLECT_DB_SEQUENCE_KEY_PREFIX + noteId + ":" + userId;
    }
    public static String buildUserNoteCollectZSetKey(Long userId) { return USER_NOTE_COLLECT_ZSET_KEY_PREFIX + userId; }
    public static String buildUserNoteCollectRBitmapKey(Long userId) { return USER_NOTE_COLLECT_RBITMAP_KEY_PREFIX + userId; }
    public static String buildUserNoteCollectLoadedKey(Long userId) { return USER_NOTE_COLLECT_LOADED_KEY_PREFIX + userId; }
    public static String buildUserNoteCollectLoadLockKey(Long userId) { return USER_NOTE_COLLECT_LOAD_LOCK_KEY_PREFIX + userId; }

    /** Per-user and per-note database consumer watermark for stale-event rejection. */
    public static String buildNoteLikeDbSequenceKey(long noteId, long userId) {
        return NOTE_LIKE_DB_SEQUENCE_KEY_PREFIX + noteId + ":" + userId;
    }

    /** 当日笔记点赞变更 RedisBloom 过滤器：笔记 ID。 */
    public static final String BLOOM_TODAY_NOTE_LIKE_NOTE_ID_LIST_KEY = "redisbloom:v2:dataAlign:note:like:noteIds:";

    /** 当日笔记点赞变更 RedisBloom 过滤器：笔记发布者 ID。 */
    public static final String BLOOM_TODAY_NOTE_LIKE_USER_ID_LIST_KEY = "redisbloom:v2:dataAlign:note:like:userIds:";

    /** 当日笔记发布、删除变更发布者 ID RedisBloom 过滤器。 */
    public static final String BLOOM_TODAY_USER_NOTE_OPERATE_LIST_KEY = "redisbloom:v2:dataAlign:user:note:operators:";

    private RedisKeyConstants() {
    }

    public static String buildVerificationCodeKey(String phone) {
        return VERIFICATION_CODE_KEY_PREFIX + phone;
    }

    public static String buildRolePermissionsKey(String roleKey) {
        return ROLE_PERMISSIONS_KEY_PREFIX + roleKey;
    }

    /**
     * 构建用户信息缓存键。
     * @param userId 用户 ID
     * @return 用户信息缓存键
     */
    public static String buildUserInfoKey(Long userId) {
        return USER_INFO_KEY_PREFIX + userId;
    }

    /** 构建用户主页资料缓存键。 */
    public static String buildUserProfileKey(String xiaohongshuId) {
        return USER_PROFILE_KEY_PREFIX + xiaohongshuId;
    }

    /** 构建用户笔记点赞 ZSet 键。 */
    public static String buildUserNoteLikeZSetKey(Long userId) {
        return USER_NOTE_LIKE_ZSET_KEY_PREFIX + userId;
    }

    /** 构建用户笔记点赞 64 位 Roaring Bitmap 键。 */
    public static String buildUserNoteLikeRBitmapKey(Long userId) {
        return USER_NOTE_LIKE_RBITMAP_KEY_PREFIX + userId;
    }

    public static String buildUserNoteLikeLoadedKey(Long userId) {
        return USER_NOTE_LIKE_LOADED_KEY_PREFIX + userId;
    }

    public static String buildUserNoteLikeLoadLockKey(Long userId) {
        return USER_NOTE_LIKE_LOAD_LOCK_KEY_PREFIX + userId;
    }

    /** 构建指定日期的笔记点赞变更笔记 ID 布隆过滤器键。 */
    public static String buildBloomUserNoteLikeNoteIdListKey(String date) {
        return BLOOM_TODAY_NOTE_LIKE_NOTE_ID_LIST_KEY + date;
    }

    /** 构建指定日期的笔记点赞变更发布者 ID 布隆过滤器键。 */
    public static String buildBloomUserNoteLikeUserIdListKey(String date) {
        return BLOOM_TODAY_NOTE_LIKE_USER_ID_LIST_KEY + date;
    }

    /** 构建指定日期的笔记发布、删除变更发布者 ID 布隆过滤器键。 */
    public static String buildBloomUserNoteOperateListKey(String date) {
        return BLOOM_TODAY_USER_NOTE_OPERATE_LIST_KEY + date;
    }
}
