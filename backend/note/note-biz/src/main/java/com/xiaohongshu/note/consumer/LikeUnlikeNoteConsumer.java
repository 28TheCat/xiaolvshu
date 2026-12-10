package com.xiaohongshu.note.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.note.constant.MQConstants;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import com.xiaohongshu.note.service.impl.NoteUnlikePersistence;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/** 原生 RocketMQ 顺序批量监听器，批量提交点赞关系写库事务。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq.consumer", name = "enabled", havingValue = "true")
public class LikeUnlikeNoteConsumer implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(LikeUnlikeNoteConsumer.class);
    private static final int CONSUME_BATCH_SIZE = 100;
    private static final double MAX_EVENTS_PER_SECOND = 5000.0;

    private final ObjectMapper json;
    private final NoteUnlikePersistence persistence;
    private final String nameServer;
    private final RateLimiter rateLimiter = RateLimiter.create(MAX_EVENTS_PER_SECOND);
    private volatile DefaultMQPushConsumer consumer;

    public LikeUnlikeNoteConsumer(ObjectMapper json, NoteUnlikePersistence persistence,
            @Value("${rocketmq.name-server}") String nameServer) {
        this.json = json;
        this.persistence = persistence;
        this.nameServer = nameServer;
    }

    @Override
    public synchronized void start() {
        if (consumer != null) return;
        DefaultMQPushConsumer client = new DefaultMQPushConsumer(MQConstants.GROUP_NOTE_LIKE_UNLIKE);
        client.setNamesrvAddr(nameServer);
        client.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
        client.setConsumeMessageBatchMaxSize(CONSUME_BATCH_SIZE);
        client.setConsumeThreadMin(8);
        client.setConsumeThreadMax(32);
        try {
            client.subscribe(MQConstants.TOPIC_NOTE_LIKE_UNLIKE, "*");
            // 发布端按 noteId 使用 syncSendOrderly；消费端也须保留同队列的事件顺序。
            client.registerMessageListener((MessageListenerOrderly) this::consumeBatch);
            client.start();
            consumer = client;
        } catch (Exception failure) {
            client.shutdown();
            throw new IllegalStateException("点赞关系批量消费者启动失败", failure);
        }
    }

    private ConsumeOrderlyStatus consumeBatch(List<MessageExt> messages, ConsumeOrderlyContext context) {
        try {
            if (messages == null || messages.isEmpty()) return ConsumeOrderlyStatus.SUCCESS;

            // 按消息数获取令牌，限制所有消费者实例内本实例的数据库写入速率。
            rateLimiter.acquire(messages.size());
            List<NoteUnlikeEvent> events = deserializeBatch(messages);

            // 一次事务内批量写入点赞关系并刷新受影响笔记的点赞数。
            persistence.applyBatch(events);
            log.debug("点赞/取消点赞批次落库成功，消息数={}", events.size());
            return ConsumeOrderlyStatus.SUCCESS;
        } catch (Exception failure) {
            log.error("点赞/取消点赞批次落库失败，将由 RocketMQ 重试；消息数={}",
                    messages == null ? 0 : messages.size(), failure);
            return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
        }
    }

    private List<NoteUnlikeEvent> deserializeBatch(List<MessageExt> messages) throws Exception {
        List<NoteUnlikeEvent> events = new ArrayList<>(messages.size());
        for (MessageExt message : messages) {
            events.add(json.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8), NoteUnlikeEvent.class));
        }
        return events;
    }

    @Override
    public synchronized void stop() {
        if (consumer != null) {
            consumer.shutdown();
            consumer = null;
        }
    }

    @Override public boolean isRunning() { return consumer != null; }
    @Override public boolean isAutoStartup() { return true; }
    @Override public int getPhase() { return Integer.MAX_VALUE - 100; }
    @Override public void stop(Runnable callback) { stop(); callback.run(); }
}
