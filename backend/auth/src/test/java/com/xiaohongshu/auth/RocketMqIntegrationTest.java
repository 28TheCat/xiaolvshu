package com.xiaohongshu.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiaohongshu.auth.config.RocketMqConfig;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.common.message.Message;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class RocketMqIntegrationTest {
    @Test
    @EnabledIfSystemProperty(named = "rocketmq.integration", matches = "true")
    void producerBeanSendsAndConsumerReceives() {
        String value = UUID.randomUUID().toString();
        CountDownLatch received = new CountDownLatch(1);
        new ApplicationContextRunner().withUserConfiguration(RocketMqConfig.class)
                .withPropertyValues("rocketmq.enabled=true", "rocketmq.name-server=127.0.0.1:9876",
                        "rocketmq.producer-group=xiaohongshu-test-producer")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    DefaultMQPushConsumer consumer = new DefaultMQPushConsumer("test_" + UUID.randomUUID().toString().replace("-", ""));
                    consumer.setNamesrvAddr("127.0.0.1:9876");
                    consumer.subscribe("xiaohongshu_integration_test", "*");
                    consumer.registerMessageListener((MessageListenerConcurrently) (messages, ignored) -> {
                        if (messages.stream().anyMatch(m -> value.equals(new String(m.getBody(), StandardCharsets.UTF_8)))) received.countDown();
                        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
                    });
                    try {
                        consumer.start();
                        DefaultMQProducer producer = context.getBean(DefaultMQProducer.class);
                        for (int i = 0; i < 15 && received.getCount() != 0; i++) {
                            assertThat(producer.send(new Message("xiaohongshu_integration_test", value.getBytes(StandardCharsets.UTF_8))).getSendStatus()).isEqualTo(SendStatus.SEND_OK);
                            received.await(1, TimeUnit.SECONDS);
                        }
                        assertThat(received.getCount()).isZero();
                    } finally {
                        consumer.shutdown();
                    }
                });
    }
}
