package com.xiaohongshu.auth;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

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
    private RedisTemplate<String, Object> redisTemplate;

    @Test
    void testSetKeyValue() {
        String key = "auth:test:" + UUID.randomUUID();
        try {
            redisTemplate.opsForValue().set(key, "test", Duration.ofMinutes(1));
            assertThat(redisTemplate.opsForValue().get(key)).isEqualTo("test");
        } finally {
            redisTemplate.delete(key);
        }
    }
}
