package com.xiaohongshu.userrelation.config;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.userrelation.constant.MQConstants;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.core.env.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 关注关系 MQ 消费组总速率配置；Nacos 刷新时同步调整本地与 Redis 共享限流器。 */
@Configuration(proxyBeanMethods = false)
public class FollowUnfollowMqConsumerRateLimitConfig {

    private static final Logger log = LoggerFactory.getLogger(FollowUnfollowMqConsumerRateLimitConfig.class);

    private static final String RATE_PROPERTY = "user-relation.mq.consume-rate-per-second";
    private static final String DISTRIBUTED_LIMITER_KEY =
            "user-relation:mq:rate:" + MQConstants.GROUP_FOLLOW_OR_UNFOLLOW;

    private final RateLimiter rateLimiter;
    private final Environment environment;
    private final ObjectProvider<RedisDistributedRateLimiter> distributedRateLimiter;

    public FollowUnfollowMqConsumerRateLimitConfig(
            @Value("${user-relation.mq.consume-rate-per-second:5000}") double consumeRatePerSecond,
            Environment environment,
            ObjectProvider<RedisDistributedRateLimiter> distributedRateLimiter) {
        validateRate(consumeRatePerSecond);
        this.rateLimiter = RateLimiter.create(consumeRatePerSecond);
        this.environment = environment;
        this.distributedRateLimiter = distributedRateLimiter;
        log.info("关注关系 MQ 消费组共享限速初始化为 {} 条/秒", consumeRatePerSecond);
    }

    @Bean(name = "followUnfollowMqConsumerRateLimiter")
    public RateLimiter followUnfollowMqConsumerRateLimiter() {
        return rateLimiter;
    }

    @Bean(name = "followUnfollowMqConsumerDistributedRateLimiter")
    public RedisDistributedRateLimiter followUnfollowMqConsumerDistributedRateLimiter(
            StringRedisTemplate redis) {
        return new RedisDistributedRateLimiter(redis, DISTRIBUTED_LIMITER_KEY, rateLimiter.getRate());
    }

    /** EnvironmentChangeEvent is published when the Nacos Config Data source refreshes. */
    @EventListener(EnvironmentChangeEvent.class)
    public void onEnvironmentChange(EnvironmentChangeEvent event) {
        if (event.getKeys().contains(RATE_PROPERTY)) {
            double newRate = environment.getProperty(RATE_PROPERTY, Double.class, 5000.0);
            validateRate(newRate);
            rateLimiter.setRate(newRate);
            distributedRateLimiter.ifAvailable(limiter -> limiter.setRate(newRate));
            log.info("关注关系 MQ 消费组共享限速已通过配置刷新调整为 {} 条/秒", newRate);
        }
    }

    private static void validateRate(double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("MQ 消费速率必须是大于 0 的有限数值");
        }
    }
}
