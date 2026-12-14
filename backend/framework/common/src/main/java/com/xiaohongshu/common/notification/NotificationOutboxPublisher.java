package com.xiaohongshu.common.notification;

import java.util.List;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.ObjectProvider;

/** At-least-once relay from each service's local MySQL outbox to RocketMQ. */
@Component
@ConditionalOnProperty(prefix = "notification.outbox", name = "enabled", havingValue = "true")
public class NotificationOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(NotificationOutboxPublisher.class);
    public static final String TOPIC = "NotificationEventTopic";
    private final JdbcTemplate jdbc;
    private final ObjectProvider<RocketMQTemplate> mqProvider;

    public NotificationOutboxPublisher(JdbcTemplate jdbc, ObjectProvider<RocketMQTemplate> mqProvider) {
        this.jdbc = jdbc;
        this.mqProvider = mqProvider;
    }

    @Scheduled(fixedDelayString = "${notification.outbox-poll-ms:1000}")
    public void publish() {
        RocketMQTemplate mq = mqProvider.getIfAvailable();
        if (mq == null) return;
        List<Pending> rows = jdbc.query("SELECT id, body FROM t_notification_outbox ORDER BY id LIMIT 50",
                (rs, n) -> new Pending(rs.getLong(1), rs.getString(2)));
        for (Pending row : rows) {
            try {
                SendResult result = mq.syncSend(TOPIC, row.body(), 3000);
                if (result == null || result.getSendStatus() != SendStatus.SEND_OK) {
                    log.warn("Broker did not confirm outbox event {}, status={}", row.id(),
                            result == null ? null : result.getSendStatus());
                    continue;
                }
                jdbc.update("DELETE FROM t_notification_outbox WHERE id=?", row.id());
            } catch (Exception failure) {
                log.warn("Notification outbox relay failed; event {} remains pending", row.id(), failure);
            }
        }
    }

    private record Pending(long id, String body) { }
}
