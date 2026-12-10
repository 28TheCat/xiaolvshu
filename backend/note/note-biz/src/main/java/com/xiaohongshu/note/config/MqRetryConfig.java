package com.xiaohongshu.note.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/** Bounded retry policy used by durable MQ outbox publishers. */
@Configuration(proxyBeanMethods = false)
public class MqRetryConfig {
    @Bean
    RetryTemplate noteMqRetryTemplate(@Value("${note.mq.retry.max-attempts:3}") int maxAttempts,
                                      @Value("${note.mq.retry.initial-interval-ms:500}") long initialInterval,
                                      @Value("${note.mq.retry.multiplier:2.0}") double multiplier) {
        ExponentialBackOffPolicy backOff = new ExponentialBackOffPolicy();
        backOff.setInitialInterval(initialInterval);
        backOff.setMultiplier(multiplier);
        RetryTemplate template = new RetryTemplate();
        template.setRetryPolicy(new SimpleRetryPolicy(maxAttempts));
        template.setBackOffPolicy(backOff);
        return template;
    }
}
