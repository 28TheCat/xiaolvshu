package com.xiaohongshu.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * RedisTemplate 配置类，定制 Key 与 Value 的序列化策略以避免 JDK 默认序列化带来的可读性与跨语言兼容问题。
 */
@Configuration(proxyBeanMethods = false)
public class RedisTemplateConfig {

    /**
     * 构建并配置全局 {@link RedisTemplate} Bean。
     *
     * @param connectionFactory Redis 连接工厂
     * @return 配置好序列化器的 {@link RedisTemplate} 实例
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        // Key 和 HashKey 采用纯字符串序列化，保证在 Redis 客户端中可读
        var keys = new StringRedisSerializer();
        // Value 和 HashValue 采用 Jackson JSON 序列化，兼顾可读性与通用对象存储
        var values = new Jackson2JsonRedisSerializer<>(Object.class);
        template.setKeySerializer(keys);
        template.setHashKeySerializer(keys);
        template.setValueSerializer(values);
        template.setHashValueSerializer(values);
        template.afterPropertiesSet();
        return template;
    }
}
