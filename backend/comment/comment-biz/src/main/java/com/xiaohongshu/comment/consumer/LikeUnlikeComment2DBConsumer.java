package com.xiaohongshu.comment.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import com.xiaohongshu.comment.service.CommentLikePersistenceService;
import com.xiaohongshu.comment.service.CommentWriteRateLimiter;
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

/** 按用户顺序批量合并并写入评论点赞关系。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq", name = {"enabled", "consumer.enabled"}, havingValue = "true")
public class LikeUnlikeComment2DBConsumer implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(LikeUnlikeComment2DBConsumer.class);
    private static final int BATCH_SIZE = 30;

    private final ObjectMapper json;
    private final CommentLikePersistenceService persistence;
    private final CommentWriteRateLimiter rateLimiter;
    private final String nameServer;
    private volatile DefaultMQPushConsumer consumer;

    public LikeUnlikeComment2DBConsumer(ObjectMapper json, CommentLikePersistenceService persistence,
            CommentWriteRateLimiter rateLimiter, @Value("${rocketmq.name-server}") String nameServer) {
        this.json = json;
        this.persistence = persistence;
        this.rateLimiter = rateLimiter;
        this.nameServer = nameServer;
    }

    @Override
    public synchronized void start() {
        if (consumer != null) return;
        DefaultMQPushConsumer client = new DefaultMQPushConsumer(MQConstants.GROUP_COMMENT_LIKE_UNLIKE);
        client.setNamesrvAddr(nameServer);
        client.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
        client.setConsumeMessageBatchMaxSize(BATCH_SIZE);
        client.setMaxReconsumeTimes(16);
        try {
            client.subscribe(MQConstants.TOPIC_COMMENT_LIKE_UNLIKE, "*");
            client.registerMessageListener((MessageListenerOrderly) this::consumeBatch);
            client.start();
            consumer = client;
        } catch (Exception failure) {
            client.shutdown();
            throw new IllegalStateException("评论点赞批量消费者启动失败", failure);
        }
    }

    private ConsumeOrderlyStatus consumeBatch(List<MessageExt> messages, ConsumeOrderlyContext context) {
        try {
            if (messages == null || messages.isEmpty()) return ConsumeOrderlyStatus.SUCCESS;
            List<CommentLikeEvent> events = new ArrayList<>(messages.size());
            for (MessageExt message : messages) {
                String body = new String(message.getBody(), StandardCharsets.UTF_8);
                try {
                    events.add(json.readValue(body, CommentLikeEvent.class));
                } catch (Exception legacyPayload) {
                    // Accept messages emitted by the previous {userId, commentId, type} payload shape.
                    var node = json.readTree(body);
                    long userId = node.path("userId").asLong();
                    long commentId = node.path("commentId").asLong();
                    int type = node.path("type").asInt(-1);
                    CommentLikeEvent.Action action = type == 1 ? CommentLikeEvent.Action.LIKE
                            : type == 0 ? CommentLikeEvent.Action.UNLIKE : null;
                    events.add(new CommentLikeEvent(java.util.UUID.randomUUID(), userId, commentId,
                            action, System.currentTimeMillis()));
                }
            }
            for (int i = 0; i < events.size(); i++) rateLimiter.acquire(1);
            persistence.applyBatch(events);
            log.debug("评论点赞批量写库完成, messageCount: {}, mergedCount: {}", events.size(),
                    events.stream().map(event -> event.userId() + ":" + event.commentId()).distinct().count());
            return ConsumeOrderlyStatus.SUCCESS;
        } catch (Exception failure) {
            log.error("评论点赞批量写库失败，等待 RocketMQ 重试, messageCount: {}",
                    messages == null ? 0 : messages.size(), failure);
            return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
        }
    }

    @Override public synchronized void stop() {
        if (consumer != null) { consumer.shutdown(); consumer = null; }
    }
    @Override public boolean isRunning() { return consumer != null; }
    @Override public boolean isAutoStartup() { return true; }
    @Override public int getPhase() { return Integer.MAX_VALUE - 100; }
    @Override public void stop(Runnable callback) { stop(); callback.run(); }
}
