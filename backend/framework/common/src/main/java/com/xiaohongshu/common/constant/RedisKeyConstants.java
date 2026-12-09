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
}
