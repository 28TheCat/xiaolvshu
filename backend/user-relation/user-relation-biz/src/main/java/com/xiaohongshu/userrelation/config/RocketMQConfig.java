package com.xiaohongshu.userrelation.config;

import org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** 用户关系服务的 RocketMQ 配置。 */
@Configuration(proxyBeanMethods = false)
@Import(RocketMQAutoConfiguration.class)
public class RocketMQConfig {
}
