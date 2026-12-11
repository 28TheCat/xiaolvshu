package com.xiaohongshu.notification.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.notification.NotificationOutboxPublisher;
import com.xiaohongshu.notification.service.NotificationService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/** Dedicated consumer group; RocketMQ retries when parsing or the DB transaction fails. */
@Component
@RocketMQMessageListener(topic = NotificationOutboxPublisher.TOPIC,
        consumerGroup = "xiaohashu_notification_events_group")
public class NotificationEventConsumer implements RocketMQListener<String> {
    private final ObjectMapper json;
    private final NotificationService notifications;

    public NotificationEventConsumer(ObjectMapper json, NotificationService notifications) {
        this.json = json;
        this.notifications = notifications;
    }

    @Override
    public void onMessage(String body) {
        try {
            JsonNode event = json.readTree(body);
            notifications.createFromOutbox(event);
        } catch (Exception failure) {
            throw new IllegalStateException("notification event persistence failed; request MQ retry", failure);
        }
    }
}
