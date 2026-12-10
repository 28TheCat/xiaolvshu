package com.xiaohongshu.userrelation.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

/**
 * 基于 Redis Lua 脚本实现的分布式令牌桶限流器。
 *
 * <p>同一消费组内的多个实例共享同一个 {@code redisKey}，通过原子脚本计算并预留下一个可用时间槽，
 * 从而在分布式环境下精确控制全局消费速率。
 */
public class RedisDistributedRateLimiter {

    private static final DefaultRedisScript<Long> ACQUIRE_SCRIPT = createScript();

    private final StringRedisTemplate redis;
    private final String redisKey;
    private volatile double permitsPerSecond;

    /**
     * 构造分布式限流器实例。
     *
     * @param redis            Redis 字符串操作模板
     * @param redisKey         限流器在 Redis 中使用的共享键名
     * @param permitsPerSecond 每秒允许通过的许可数（QPS 上限）
     * @throws IllegalArgumentException 当 {@code permitsPerSecond} 非有限正数时抛出
     */
    public RedisDistributedRateLimiter(StringRedisTemplate redis, String redisKey, double permitsPerSecond) {
        this.redis = redis;
        this.redisKey = redisKey;
        setRate(permitsPerSecond);
    }

    /**
     * 动态调整限流器的每秒许可数。
     *
     * @param permitsPerSecond 新的每秒允许许可数，必须为大于 0 的有限数值
     * @throws IllegalArgumentException 当速率值非法（非正数或 NaN/Infinity）时抛出
     */
    public void setRate(double permitsPerSecond) {
        if (!Double.isFinite(permitsPerSecond) || permitsPerSecond <= 0) {
            throw new IllegalArgumentException("MQ 消费速率必须是大于 0 的有限数值");
        }
        this.permitsPerSecond = permitsPerSecond;
    }

    /**
     * 跨进程原子性地预留一个消费许可，并在需要时阻塞等待至该时间槽生效。
     *
     * @throws IllegalStateException 当 Redis 未返回有效等待时间，或等待期间当前线程被中断时抛出
     */
    public void acquire() {
        Long waitMicros = redis.execute(ACQUIRE_SCRIPT,
                List.of(redisKey), Double.toString(permitsPerSecond));
        if (waitMicros == null) {
            throw new IllegalStateException("Redis 共享限流器未返回等待时间");
        }
        if (waitMicros > 0) {
            long deadline = System.nanoTime() + TimeUnit.MICROSECONDS.toNanos(waitMicros);
            long remaining;
            while ((remaining = deadline - System.nanoTime()) > 0) {
                LockSupport.parkNanos(remaining);
                if (Thread.interrupted()) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("等待 MQ 共享限流令牌时线程被中断");
                }
            }
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("等待 MQ 共享限流令牌时线程被中断");
            }
        }
    }

    private static DefaultRedisScript<Long> createScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/distributed_rate_limit.lua"));
        script.setResultType(Long.class);
        return script;
    }
}
