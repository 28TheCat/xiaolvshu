package com.xiaohongshu.userrelation.config;

import com.google.common.util.concurrent.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** 关注关系 MQ 消费速率配置，可随 Nacos 配置刷新动态调整。 */
@Configuration(proxyBeanMethods = false)
public class FollowUnfollowMqConsumerRateLimitConfig {

    private static final String RATE_PROPERTY = "user-relation.mq.consume-rate-per-second";

    private final RateLimiter rateLimiter;
    private final Environment environment;

    public FollowUnfollowMqConsumerRateLimitConfig(
            @Value("${user-relation.mq.consume-rate-per-second:5000}") double consumeRatePerSecond,
            Environment environment) {
        validateRate(consumeRatePerSecond);
        this.rateLimiter = RateLimiter.create(consumeRatePerSecond);
        this.environment = environment;
    }

    @Bean(name = "followUnfollowMqConsumerRateLimiter")
    public RateLimiter followUnfollowMqConsumerRateLimiter() {
        return rateLimiter;
    }

    /** EnvironmentChangeEvent is published when the Nacos Config Data source refreshes. */
    @EventListener(EnvironmentChangeEvent.class)
    public void onEnvironmentChange(EnvironmentChangeEvent event) {
        if (event.getKeys().contains(RATE_PROPERTY)) {
            double newRate = environment.getProperty(RATE_PROPERTY, Double.class, 5000.0);
            validateRate(newRate);
            rateLimiter.setRate(newRate);
        }
    }

    private static void validateRate(double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("MQ 消费速率必须是大于 0 的有限数值");
        }
    }
}
