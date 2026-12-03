package com.xiaohongshu.auth;

import com.xiaohongshu.auth.config.RedisTemplateConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisConfigTest {
    @Test
    void configuresJsonValuesAndStringKeysAlongsideStringTemplate() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RedisAutoConfiguration.class))
                .withUserConfiguration(RedisTemplateConfig.class)
                .withBean(RedisConnectionFactory.class, () -> mock(RedisConnectionFactory.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(StringRedisTemplate.class);
                    RedisTemplate<?, ?> template = context.getBean("redisTemplate", RedisTemplate.class);
                    @SuppressWarnings("unchecked")
                    var keySerializer = (org.springframework.data.redis.serializer.RedisSerializer<Object>) template.getKeySerializer();
                    assertThat(keySerializer.serialize("key"))
                            .isEqualTo("key".getBytes(StandardCharsets.UTF_8));
                    @SuppressWarnings("unchecked")
                    var serializer = (org.springframework.data.redis.serializer.RedisSerializer<Object>) template.getValueSerializer();
                    assertThat(serializer.deserialize(serializer.serialize(Map.of("name", "test"))))
                            .isEqualTo(Map.of("name", "test"));
                    assertThat(template.getHashKeySerializer()).isSameAs(template.getKeySerializer());
                    assertThat(template.getHashValueSerializer()).isSameAs(template.getValueSerializer());
                });
    }
}
