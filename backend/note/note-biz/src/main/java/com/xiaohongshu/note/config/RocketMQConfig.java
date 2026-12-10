package com.xiaohongshu.note.config;

import org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Explicitly imports RocketMQ Spring Boot auto-configuration. */
@Configuration(proxyBeanMethods = false)
@Import(RocketMQAutoConfiguration.class)
@EnableScheduling
public class RocketMQConfig {
}
