package com.xiaohongshu.user.registration;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 小红书号分布式 ID 生成器。
 * <p>
 * 以数据库中已分配的最大数字小红书号和 Redis 计数器中的较大值为基准，
 * 通过 Redis Lua 脚本原子分配下一个号码。Redis 键丢失或回退时可从用户表恢复。
 */
@Service
public class XiaohongshuIdGenerator {
    /** 数据库字段为 VARCHAR(15)，因此小红书号最多 15 位。 */
    private static final long MAX_ID = 999_999_999_999_999L;

    /**
     * 原子取 max(databaseMax, redisCurrent, 9999) + 1，并将结果写回 Redis。
     * Lua 保证多实例并发时不会分配重复号码。
     */
    private static final DefaultRedisScript<Long> NEXT = new DefaultRedisScript<>(
            "local dbMax = tonumber(ARGV[1]); " +
            "if not dbMax or dbMax < 9999 or dbMax > 999999999999999 then return -1 end; " +
            "local currentText = redis.call('GET', KEYS[1]); " +
            "local current = tonumber(currentText); " +
            "if currentText and (not current or current % 1 ~= 0 or current < 0 or current > 999999999999999) then return -1 end; " +
            "local base = math.max(dbMax, current or 9999, 9999); " +
            "if base >= 999999999999999 then return -1 end; " +
            "local next = base + 1; " +
            "redis.call('SET', KEYS[1], string.format('%.0f', next)); " +
            "return next", Long.class);

    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final String key;

    public XiaohongshuIdGenerator(JdbcTemplate jdbc, StringRedisTemplate redis,
            @Value("${user.id-generator.redis-key:${auth.id-generator.redis-key:"
                    + RedisKeyConstants.XIAOHASHU_ID_GENERATOR_KEY + "}}") String key) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.key = key;
    }

    /**
     * 分配下一个小红书号。每次从用户表读取已有最大号作为 Redis 计数器的安全下限，
     * 无需独立的 MySQL 水位表。
     */
    public String nextId() {
        Long dbMax = jdbc.queryForObject(
                "SELECT COALESCE(MAX(CAST(xiaohongshu_id AS DECIMAL(15, 0))), 9999) " +
                        "FROM t_user WHERE REGEXP_LIKE(xiaohongshu_id, '^[0-9]{1,15}$')",
                Long.class);
        if (dbMax == null || dbMax < 9999 || dbMax > MAX_ID) {
            throw unavailable("Database Xiaohongshu ID is outside its valid range");
        }

        Long next = redis.execute(NEXT, List.of(key), Long.toString(dbMax));
        if (next == null || next <= dbMax || next > MAX_ID) {
            throw unavailable("Could not allocate a valid Xiaohongshu ID");
        }
        return Long.toString(next);
    }

    private static DataAccessResourceFailureException unavailable(String message) {
        return new DataAccessResourceFailureException(message);
    }
}
