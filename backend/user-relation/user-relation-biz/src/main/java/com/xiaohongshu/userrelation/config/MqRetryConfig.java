package com.xiaohongshu.userrelation.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class MqRetryConfig {
    @Bean
    RetryTemplate relationMqRetryTemplate(@Value("${user-relation.mq.send-retry.max-attempts:3}") int maxAttempts,
                                          @Value("${user-relation.mq.send-retry.initial-interval-ms:500}") long initialInterval,
                                          @Value("${user-relation.mq.send-retry.multiplier:2.0}") double multiplier) {
        ExponentialBackOffPolicy backOff = new ExponentialBackOffPolicy();
        backOff.setInitialInterval(initialInterval);
        backOff.setMultiplier(multiplier);
        RetryTemplate template = new RetryTemplate();
        template.setRetryPolicy(new SimpleRetryPolicy(maxAttempts));
        template.setBackOffPolicy(backOff);
        return template;
    }
}
