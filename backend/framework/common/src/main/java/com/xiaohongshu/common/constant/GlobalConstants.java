package com.xiaohongshu.common.constant;

/**
 * 全局通用常量类，集中维护跨服务传递的用户标识请求头与上下文键名等基础常量。
 */
public final class GlobalConstants {
    /** 网关透传至下游微服务的用户 ID HTTP 请求头名称 */
    public static final String USER_ID_HEADER = "userId";
    /** 请求上下文中存储当前登录用户 ID 的键名（与请求头名称保持一致） */
    public static final String USER_ID = USER_ID_HEADER;

    /**
     * 私有构造方法，禁止外部实例化常量类。
     */
    private GlobalConstants() {
    }
}
