package com.xiaohongshu.note.config;

import org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Explicitly imports RocketMQ Spring Boot auto-configuration. */
@Configuration(proxyBeanMethods = false)
@Import(RocketMQAutoConfiguration.class)
public class RocketMQConfig {
}
