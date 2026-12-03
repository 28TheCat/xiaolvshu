package com.xiaohongshu.common;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;

/**
 * 会话版本号守卫组件。
 * <p>
 * 通过比对 Sa-Token TokenSession 中缓存的会话版本号与数据库 {@code t_user.session_version}，
 * 在修改密码、强制下线或账号异常时实现旧登录态的即时失效校验。
 */
public class SessionVersionGuard {
    /** 存储在 Sa-Token TokenSession 中的会话版本号字段键名 */
    private static final String VERSION_KEY = "sessionVersion";
    /** 查询用户当前有效会话版本号的 SQL 语句 */
    private static final String READ_VERSION = """
            SELECT session_version FROM t_user
            WHERE id = ?
            """;
    /** JDBC 操作模板，用于读取数据库中的最新会话版本号 */
    private final JdbcOperations jdbc;

    /**
     * 构造会话版本号守卫实例。
     *
     * @param jdbc Spring JDBC 操作模板
     */
    public SessionVersionGuard(JdbcOperations jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 将用户登录时的会话版本号写入指定 Token 对应的 Sa-Token TokenSession。
     *
     * @param token   Sa-Token 登录凭证
     * @param version 当前有效的会话版本号
     */
    public static void record(String token, long version) {
        // 统一以字符串形式持久化版本号，避免不同序列化器导致的 Long/Integer 类型匹配差异
        StpUtil.getTokenSessionByToken(token).set(VERSION_KEY, Long.toString(version));
    }

    /**
     * 校验当前请求 Token 的会话版本号是否与期望版本一致。
     *
     * @param version 数据库中记录的最新会话版本号
     * @return 若 TokenSession 存在且版本号一致返回 {@code true}，否则返回 {@code false}
     */
    public static boolean matchesToken(long version) {
        return Long.toString(version).equals(currentTokenVersion());
    }

    /**
     * 获取当前请求 TokenSession 中记录的会话版本号。
     *
     * @return 当前 Token 的会话版本号；没有 TokenSession 或版本号时返回 {@code null}
     */
    public static String currentTokenVersion() {
        // 传入 false 避免在无有效会话时被动创建空 TokenSession
        var session = StpUtil.getStpLogic().getTokenSession(false);
        Object version = session == null ? null : session.get(VERSION_KEY);
        return version == null ? null : version.toString();
    }

    /**
     * 校验当前 Sa-Token 登录用户的会话是否仍为最新版本。
     *
     * @return 当前会话有效返回 {@code true}，未登录或版本已过期返回 {@code false}
     * @throws VersionLookupException 当数据库查询会话版本号失败时抛出
     */
    public boolean isCurrent() {
        return isCurrent(StpUtil.getLoginIdDefaultNull());
    }

    /**
     * 校验指定登录 ID 的当前请求 Token 会话版本号是否与数据库一致。
     *
     * @param loginId Sa-Token 中的登录用户 ID
     * @return 版本号匹配返回 {@code true}，ID 非法、用户不存在或版本不匹配返回 {@code false}
     * @throws VersionLookupException 当查询数据库发生 {@link DataAccessException} 时抛出
     */
    public boolean isCurrent(Object loginId) {
        if (loginId == null) return false;
        return isCurrent(loginId, currentTokenVersion());
    }

    /**
     * 校验指定登录 ID 与已捕获的 TokenSession 版本号是否与数据库一致。
     *
     * @param loginId Sa-Token 中的登录用户 ID
     * @param tokenVersion 当前请求 TokenSession 中捕获的会话版本号
     * @return 版本号匹配返回 {@code true}，ID 非法、用户不存在或版本不匹配返回 {@code false}
     * @throws VersionLookupException 当查询数据库发生 {@link DataAccessException} 时抛出
     */
    public boolean isCurrent(Object loginId, String tokenVersion) {
        if (loginId == null) return false;
        long id;
        try {
            id = Long.parseLong(loginId.toString());
        } catch (NumberFormatException ex) {
            // 非法格式的 loginId 视为无效会话，直接拒绝放行
            return false;
        }
        try {
            // 查询数据库最新 session_version 并与当前 TokenSession 中的版本比对
            var versions = jdbc.query(READ_VERSION, (row, index) -> row.getLong(1), id);
            return !versions.isEmpty() && Long.toString(versions.get(0)).equals(tokenVersion);
        } catch (DataAccessException ex) {
            // 将底层数据库异常显式转换为 VersionLookupException，便于鉴权层区分“版本失效”与“存储不可用”
            throw new VersionLookupException(ex);
        }
    }

    /**
     * 读取账号会话版本号失败时抛出的运行时异常。
     */
    public static final class VersionLookupException extends RuntimeException {
        /**
         * 使用底层数据访问异常构造异常实例。
         *
         * @param cause 触发查询失败的 Spring {@link DataAccessException}
         */
        public VersionLookupException(DataAccessException cause) {
            super("Could not read account session version", cause);
        }
    }
}
