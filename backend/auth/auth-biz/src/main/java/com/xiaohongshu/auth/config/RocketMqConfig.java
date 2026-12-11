package com.xiaohongshu.auth.config;

import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ 生产者配置类。
 * <p>仅在 {@code rocketmq.enabled=true} 时启用，负责初始化并托管认证服务使用的 {@link DefaultMQProducer} 实例。</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class RocketMqConfig {
    /**
     * 创建并启动 RocketMQ 默认消息生产者 Bean。
     * <p>通过 {@code destroyMethod = "shutdown"} 在 Spring 容器关闭时优雅释放连接资源。</p>
     *
     * @param nameServer RocketMQ NameServer 地址列表
     * @param group      生产者分组名称
     * @return 已启动的 {@link DefaultMQProducer} 实例
     * @throws MQClientException 启动 RocketMQ 客户端失败时抛出
     */
    @Bean(destroyMethod = "shutdown")
    DefaultMQProducer rocketMqProducer(@Value("${rocketmq.name-server}") String nameServer,
                                       @Value("${rocketmq.producer-group}") String group)
            throws MQClientException {
        // 初始化生产者实例并绑定 NameServer 地址后启动通信模块
        DefaultMQProducer producer = new DefaultMQProducer(group);
        producer.setNamesrvAddr(nameServer);
        producer.start();
        return producer;
    }
}
