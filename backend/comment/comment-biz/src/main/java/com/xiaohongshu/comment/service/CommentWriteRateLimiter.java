package com.xiaohongshu.comment.service;

import java.util.concurrent.locks.LockSupport;

/** 按实例限制评论批量写库速率，避免 MQ 消费速度压垮 MySQL。 */
public class CommentWriteRateLimiter {

    private final double permitsPerSecond;
    private final double capacity;
    private double available;
    private long lastRefillNanos = System.nanoTime();

    /** 构造基于令牌桶的写库限流器。 */
    public CommentWriteRateLimiter(double permitsPerSecond) {
        if (!Double.isFinite(permitsPerSecond) || permitsPerSecond <= 0) {
            throw new IllegalArgumentException("写库速率必须大于 0");
        }
        this.permitsPerSecond = permitsPerSecond;
        this.capacity = Math.max(permitsPerSecond, 1d);
        this.available = capacity;
    }

    /** 阻塞获取指定数量的写库令牌，直到令牌充足或线程被中断。 */
    public void acquire(int permits) {
        if (permits <= 0) return;
        if (permits > capacity) throw new IllegalArgumentException("单批写入量超过令牌桶容量");
        while (true) {
            long waitNanos;
            synchronized (this) {
                long now = System.nanoTime();
                available = Math.min(capacity,
                        available + (now - lastRefillNanos) * permitsPerSecond / 1_000_000_000d);
                lastRefillNanos = now;
                if (available >= permits) {
                    available -= permits;
                    return;
                }
                waitNanos = (long) Math.ceil((permits - available) / permitsPerSecond * 1_000_000_000d);
            }
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("评论批量写库限流等待被中断");
            }
            LockSupport.parkNanos(waitNanos);
        }
    }
}
