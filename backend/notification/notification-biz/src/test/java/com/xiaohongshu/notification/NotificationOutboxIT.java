package com.xiaohongshu.notification;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.notification.NotificationOutboxPublisher;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import com.xiaohongshu.notification.consumer.NotificationEventConsumer;
import com.xiaohongshu.notification.service.NotificationService;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.transaction.support.TransactionTemplate;

class NotificationOutboxIT {
    @Test
    @EnabledIfEnvironmentVariable(named = "XHS_P1_IT", matches = "1")
    void relayThroughRealBroker() throws Exception {
        String ns = "127.0.0.1:9876";
        String run = UUID.randomUUID().toString().replace("-", "");
        var ds = new DriverManagerDataSource("jdbc:mysql://127.0.0.1:13306/xhs_p1_it?allowPublicKeyRetrieval=true&useSSL=false", "root", System.getenv("XHS_IT_PASSWORD"));
        new ResourceDatabasePopulator(new FileSystemResource(Path.of("src/main/resources/db/notification.sql"))).execute(ds);
        var jdbc = new JdbcTemplate(ds);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
        var json = new ObjectMapper();
        var writer = new NotificationOutboxWriter(jdbc, json);
        var listener = new NotificationEventConsumer(json, new NotificationService(new NamedParameterJdbcTemplate(jdbc), json, null));
        var producer = new DefaultMQProducer("p" + run);
        producer.setNamesrvAddr(ns);
        producer.setNamespace("XhsP1IT");
        producer.setInstanceName(run);
        producer.setRetryTimesWhenSendFailed(0);
        var mq = new RocketMQTemplate();
        mq.setProducer(producer);
        mq.setMessageConverter(new StringMessageConverter());
        var beans = new DefaultListableBeanFactory();
        beans.registerSingleton("mq", mq);
        var relay = new NotificationOutboxPublisher(jdbc, beans.getBeanProvider(RocketMQTemplate.class));
        var consumer = new DefaultMQPushConsumer("c" + run);
        consumer.setNamesrvAddr(ns);
        consumer.setNamespace("XhsP1IT");
        consumer.setInstanceName(run + "consumer");
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
        consumer.subscribe(NotificationOutboxPublisher.TOPIC, "*");
        var failed = new CountDownLatch(1);
        var replayed = new CountDownLatch(1);
        var retried = new CountDownLatch(1);
        var attempts = new AtomicInteger();
        consumer.registerMessageListener((MessageListenerConcurrently) (messages, context) -> {
            String body = new String(messages.get(0).getBody(), java.nio.charset.StandardCharsets.UTF_8);
            if (!body.contains(run)) return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
            try {
                attempts.incrementAndGet();
                tx.executeWithoutResult(status -> listener.onMessage(body));
                if (messages.get(0).getReconsumeTimes() > 0) retried.countDown();
                else replayed.countDown();
                return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
            } catch (RuntimeException failure) {
                if (org.springframework.core.NestedExceptionUtils.getMostSpecificCause(failure)
                        .getMessage().contains("injected insert failure")) failed.countDown();
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        });
        Runnable append = () -> writer.append("note", run, 42, 7L, 2, "test", Map.of("noteId", 123));
        String pending = "SELECT COUNT(*) FROM t_notification_outbox WHERE event_id=?";
        String received = "SELECT COUNT(*) FROM t_notification WHERE source_event_id=?";
        try {
            producer.start();
            consumer.start();
            tx.executeWithoutResult(status -> { append.run(); status.setRollbackOnly(); });
            assertEquals(0, jdbc.queryForObject(pending, Integer.class, run));
            tx.executeWithoutResult(status -> append.run());
            var offline = new DefaultMQProducer("offline" + run);
            offline.setNamespace("XhsP1IT");
            offline.setInstanceName("offline" + run);
            offline.setNamesrvAddr("127.0.0.1:1");
            offline.start();
            mq.setProducer(offline);
            try {
                relay.publish();
                assertEquals(1, jdbc.queryForObject(pending, Integer.class, run));
            } finally {
                offline.shutdown();
                mq.setProducer(producer);
            }
            jdbc.execute("CREATE TRIGGER fail_insert BEFORE INSERT ON t_notification FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected insert failure'");
            jdbc.execute("CREATE TRIGGER fail_delete BEFORE DELETE ON t_notification_outbox FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected delete failure'");
            for (int i = 0; i < 4 && failed.getCount() != 0; i++) {
                relay.publish();
                failed.await(12, TimeUnit.SECONDS);
            }
            assertEquals(0, failed.getCount(), "consumer must fail on insert");
            assertEquals(0, jdbc.queryForObject(received, Integer.class, run));
            assertEquals(1, jdbc.queryForObject(pending, Integer.class, run));
            jdbc.execute("DROP TRIGGER fail_insert");
            jdbc.execute("DROP TRIGGER fail_delete");
            relay.publish();
            assertEquals(0, jdbc.queryForObject(pending, Integer.class, run));
            assertTrue(replayed.await(60, TimeUnit.SECONDS), "expect relay replay");
            assertTrue(retried.await(80, TimeUnit.SECONDS), "expect broker redelivery with reconsumeTimes > 0");
            assertTrue(attempts.get() >= 3);
            assertEquals(1, jdbc.queryForObject(received, Integer.class, run));
            System.out.println("Outbox recovery passed, attempts=" + attempts.get());
        } finally {
            consumer.shutdown();
            producer.shutdown();
            jdbc.execute("DROP TRIGGER IF EXISTS fail_insert");
            jdbc.execute("DROP TRIGGER IF EXISTS fail_delete");
        }
    }
}
