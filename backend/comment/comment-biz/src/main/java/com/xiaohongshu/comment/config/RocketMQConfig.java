package com.xiaohongshu.comment.config;

import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** RocketMQ producer configuration for the comment service. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class RocketMQConfig {

    /** Creates and starts the comment service producer when RocketMQ is enabled. */
    @Bean(destroyMethod = "shutdown")
    DefaultMQProducer rocketMqProducer(@Value("${rocketmq.name-server}") String nameServer,
                                       @Value("${rocketmq.producer-group}") String group)
            throws MQClientException {
        DefaultMQProducer producer = new DefaultMQProducer(group);
        producer.setNamesrvAddr(nameServer);
        // RocketMQ 内置重试关闭，由 SendMqRetryHelper 的 RetryTemplate 统一重试。
        producer.setRetryTimesWhenSendFailed(0);
        producer.setRetryTimesWhenSendAsyncFailed(0);
        producer.start();
        return producer;
    }
}
