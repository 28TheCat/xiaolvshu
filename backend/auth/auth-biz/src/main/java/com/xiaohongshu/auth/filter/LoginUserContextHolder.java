package com.xiaohongshu.auth.filter;

import com.xiaohongshu.common.UserContext;

/**
 * 登录用户上下文持有器，兼容旧调用并委托给共享的 {@link UserContext}。
 * <p>
 * 请求生命周期由过滤器管理；业务代码应优先直接使用 {@link UserContext}。
 */
public final class LoginUserContextHolder {
    /**
     * 私有构造器，禁止外部实例化工具类。
     */
    private LoginUserContextHolder() {
    }

    /**
     * 将当前请求对应的用户 ID 存入线程上下文。
     *
     * @param value 用户 ID 值（通常为字符串或数字类型）
     */
    public static void setUserId(Object value) {
        if (value == null) {
            UserContext.clear();
        } else {
            UserContext.setUserId(Long.parseLong(value.toString()));
        }
    }

    /**
     * 从当前线程上下文中获取登录用户 ID。
     *
     * @return 登录用户 ID；若当前线程未绑定用户 ID 则返回 {@code null}
     */
    public static Long getUserId() {
        return UserContext.getUserId();
    }

    /**
     * 清理当前线程绑定的登录用户上下文，防止线程池复用造成内存泄漏与数据污染。
     */
    public static void remove() {
        UserContext.clear();
    }
}
