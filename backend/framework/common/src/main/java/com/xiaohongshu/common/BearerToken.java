package com.xiaohongshu.common;

import cn.dev33.satoken.context.SaHolder;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Bearer Token 请求头解析工具类
 * <p>
 * 在保留 Sa-Token 原有会话 Key 与 {@code Authorization} 请求头读取逻辑的同时，兼容标准 {@code Bearer <token>} 格式提取。
 */
public final class BearerToken {
    /** 匹配标准 HTTP Authorization Bearer 令牌格式（忽略 Bearer 大小写） */
    private static final Pattern HEADER = Pattern.compile(
            "Bearer +([A-Za-z0-9._~+/\\-]+=*)", Pattern.CASE_INSENSITIVE);

    /**
     * 私有构造器，禁止外部实例化工具类
     */
    private BearerToken() {
    }

    /**
     * 读取当前请求的认证 Token 值
     *
     * @param justCreatedKey Sa-Token 在当前请求周期内新创建 Token 的存储键名
     * @param readHeader     是否允许从 HTTP {@code Authorization} 请求头中读取
     * @param fallback       当跳过请求头读取或请求头不存在时的回退读取策略
     * @return 解析出的 Token 字符串；若携带了非法格式的 Authorization 头则返回空字符串
     */
    public static String read(String justCreatedKey, boolean readHeader, Supplier<String> fallback) {
        // 未开启请求头读取，或本次请求刚刚新签发了 Token（已在 Sa-Token Storage 中缓存），走默认回退逻辑
        if (!readHeader || SaHolder.getStorage().get(justCreatedKey) != null) {
            return fallback.get();
        }
        String authorization = SaHolder.getRequest().getHeader("Authorization");
        // 未携带 Authorization 请求头时回退到 Sa-Token 原生方式（如 Cookie 或请求参数）
        if (authorization == null) {
            return fallback.get();
        }
        // 提取 Bearer 后的令牌主体；若请求头格式不合法则返回空串以触发未认证拦截
        String token = parseAuthorization(authorization);
        return token == null ? "" : token;
    }

    /** 从 Authorization 头提取令牌，缺少请求头或格式无效时返回 null。 */
    public static String parseAuthorization(String authorization) {
        if (authorization == null) return null;
        var matcher = HEADER.matcher(authorization);
        return matcher.matches() ? matcher.group(1) : null;
    }
}
