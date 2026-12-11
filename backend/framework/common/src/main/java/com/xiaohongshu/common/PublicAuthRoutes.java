package com.xiaohongshu.common;

import java.util.Set;

/**
 * 无需登录鉴权即可公开访问的认证路由白名单。
 * <p>
 * 采用“HTTP 方法 + 空格 + 精确路径”的格式进行匹配，避免通配符放行带来越权风险。
 */
public final class PublicAuthRoutes {
    /** 允许未登录访问的精确“方法 + 路径”集合 */
    private static final Set<String> ROUTES = Set.of(
            "GET /", "GET /user/doLogin", "POST /user/doLogin", "POST /login",
            "POST /feed/recommend", "POST /user/feed-authors", "POST /categories/list",
            "POST /user/register", "POST /user/password/reset", "POST /verification/code/send",
            "GET /user/isLogin");

    /** 私有构造器，禁止外部实例化工具类 */
    private PublicAuthRoutes() { }

    /**
     * 判断指定的请求方法与路径是否属于公开免登录路由。
     *
     * @param method HTTP 请求方法（如 {@code GET}、{@code POST}）
     * @param path   请求路径（精确匹配，不含查询参数）
     * @return 若命中白名单返回 {@code true}，否则返回 {@code false}
     */
    public static boolean contains(String method, String path) {
        return ROUTES.contains(method + " " + path);
    }
}
