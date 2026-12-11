package com.xiaohongshu.dataalign.service;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/** RedisBloom accelerator for daily deduplication; database unique keys remain authoritative. */
@Component
public class DailyRedisBloomFilter {
    private static final long EXPECTED_INSERTIONS = 1_000_000L;
    private static final long TTL_SECONDS = 259_200L;

    private static final DefaultRedisScript<Long> MAY_CONTAIN = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 0 then return 0 end; "
                    + "return redis.call('BF.EXISTS', KEYS[1], ARGV[1])",
            Long.class);
    private static final DefaultRedisScript<Long> ADD = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 0 then "
                    + "redis.call('BF.RESERVE', KEYS[1], '0.01', ARGV[2], 'EXPANSION', '2'); end; "
                    + "local result = redis.call('BF.ADD', KEYS[1], ARGV[1]); "
                    + "redis.call('EXPIRE', KEYS[1], ARGV[3]); return result",
            Long.class);

    private final StringRedisTemplate redis;

    public DailyRedisBloomFilter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * An unavailable filter is treated as a possible hit so callers perform their exact DB check.
     * A definite miss can skip that check because the following write is idempotent (INSERT IGNORE).
     */
    public boolean mightContain(String key, long id) {
        try {
            return Long.valueOf(1L).equals(redis.execute(MAY_CONTAIN, List.of(key), Long.toString(id)));
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    /** Filter failures never roll back a committed database change; the filter can be repopulated. */
    public void add(String key, long id) {
        try {
            redis.execute(ADD, List.of(key), Long.toString(id),
                    Long.toString(EXPECTED_INSERTIONS), Long.toString(TTL_SECONDS));
        } catch (RuntimeException unavailable) {
            // RedisBloom is only a query accelerator; database rows and unique constraints are authoritative.
        }
    }
}
