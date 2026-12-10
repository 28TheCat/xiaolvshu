package com.xiaohongshu.comment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/** RocketMQ 发送重试配置。 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class RetryConfig {

    @Bean
    RetryTemplate retryTemplate(@Value("${retry.max-attempts:3}") int maxAttempts,
                                @Value("${retry.init-interval:1000}") long initialInterval,
                                @Value("${retry.multiplier:2}") double multiplier) {
        var backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(initialInterval);
        backOffPolicy.setMultiplier(multiplier);

        var retryTemplate = new RetryTemplate();
        retryTemplate.setRetryPolicy(new SimpleRetryPolicy(maxAttempts));
        retryTemplate.setBackOffPolicy(backOffPolicy);
        return retryTemplate;
    }
}
