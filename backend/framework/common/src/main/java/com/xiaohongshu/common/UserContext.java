package com.xiaohongshu.common;

import com.alibaba.ttl.TransmittableThreadLocal;

/**
 * 当前请求或经过 TTL 装饰的异步任务的用户身份上下文。
 * <p>
 * {@link TransmittableThreadLocal} 在任务提交时捕获已认证的用户 ID。
 * 请求结束时由过滤器调用 {@link #clear()}，异步任务结束时由 TTL 恢复线程原有上下文。
 */
public final class UserContext {
    private static final TransmittableThreadLocal<Long> USER_ID = new TransmittableThreadLocal<>() {
        @Override
        protected Long childValue(Long parentValue) {
            // 用户身份只在任务提交时传播，避免创建工作线程时继承请求身份。
            return null;
        }
    };

    /** 私有构造器，禁止外部实例化工具类 */
    private UserContext() {}

    /**
     * 获取当前请求线程的用户 ID。
     *
     * @return 已登录用户 ID；若当前请求未经过认证则返回 {@code null}
     */
    public static Long getUserId() { return USER_ID.get(); }

    /**
     * 强制获取当前请求线程的已认证用户 ID。
     *
     * @return 已验证的用户 ID
     * @throws BizException 当上下文中不存在用户 ID（未登录）时抛出 {@link CommonErrorCode#UNAUTHORIZED}
     */
    public static long requireUserId() {
        Long id = USER_ID.get();
        if (id == null) throw new BizException(CommonErrorCode.UNAUTHORIZED);
        return id;
    }

    /**
     * 设置当前线程的用户 ID，仅限认证拦截器或网关上下文解析基础设施调用。
     *
     * @param userId 已通过认证的用户 ID
     */
    public static void setUserId(long userId) { USER_ID.set(userId); }

    /**
     * 清理当前线程的用户上下文信息，避免线程池复用引起数据污染。
     */
    public static void clear() { USER_ID.remove(); }
}
