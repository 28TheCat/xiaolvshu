package com.xiaohongshu.auth;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.data.redis.host=${REDIS_HOST:127.0.0.1}",
        "spring.data.redis.port=${REDIS_PORT:6379}",
        "spring.data.redis.password=${REDIS_PASSWORD:qwe123!@#}",
        "spring.data.redis.database=${REDIS_DATABASE:0}"
})
class RedisTests {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void testSetKeyValue() {
        String key = "auth:test:" + UUID.randomUUID();
        try {
            stringRedisTemplate.opsForValue().set(key, "test", Duration.ofMinutes(1));
            assertThat(stringRedisTemplate.opsForValue().get(key)).isEqualTo("test");
        } finally {
            stringRedisTemplate.delete(key);
        }
    }
}
