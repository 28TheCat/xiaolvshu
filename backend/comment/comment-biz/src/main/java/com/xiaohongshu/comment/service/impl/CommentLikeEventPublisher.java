package com.xiaohongshu.comment.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.client.producer.MessageQueueSelector;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 将 Redis outbox 中已接受的评论点赞事件顺序转发给 RocketMQ。 */
@Component
public class CommentLikeEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(CommentLikeEventPublisher.class);
    private static final int BATCH_SIZE = 32;
    private static final long SEND_TIMEOUT_MS = 3000L;
    private static final String PUBLISH_LOCK_KEY = "comment:like:outbox:publisher-lock";
    private static final DefaultRedisScript<Long> RELEASE_LOCK = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;
    private final ObjectProvider<DefaultMQProducer> producer;
    private final RetryTemplate retryTemplate;
    private final ObjectMapper json;

    public CommentLikeEventPublisher(StringRedisTemplate redis, ObjectProvider<DefaultMQProducer> producer,
            RetryTemplate retryTemplate, ObjectMapper json) {
        this.redis = redis;
        this.producer = producer;
        this.retryTemplate = retryTemplate;
        this.json = json;
    }

    @Scheduled(fixedDelayString = "${comment.like.publish-interval-ms:1000}")
    public void publishPending() {
        DefaultMQProducer mq = producer.getIfAvailable();
        if (mq == null) return;
        String lockToken = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                PUBLISH_LOCK_KEY, lockToken, Duration.ofMinutes(10)))) return;
        try {
            String key = RedisKeyConstants.COMMENT_LIKE_OUTBOX_KEY;
            ZSetOperations<String, String> pending = redis.opsForZSet();
            Set<ZSetOperations.TypedTuple<String>> events = pending.rangeWithScores(key, 0, BATCH_SIZE - 1);
            if (events == null || events.isEmpty()) return;
            for (var entry : events) {
                String event = entry.getValue();
                try {
                    CommentLikeEvent payload = json.readValue(event, CommentLikeEvent.class)
                            .withSequence(entry.getScore().longValue());
                    String tag = payload.action() == CommentLikeEvent.Action.UNLIKE
                            ? MQConstants.TAG_UNLIKE : MQConstants.TAG_LIKE;
                    Message message = new Message(MQConstants.TOPIC_COMMENT_LIKE_UNLIKE, tag,
                            json.writeValueAsBytes(payload));
                    MessageQueueSelector selector = (queues, msg, shardKey) -> {
                        int index = Math.floorMod(shardKey.toString().hashCode(), queues.size());
                        return queues.get(index);
                    };
                    SendResult result = retryTemplate.execute(context ->
                            mq.send(message, selector, Long.toString(payload.userId()), SEND_TIMEOUT_MS));
                    if (result == null || result.getSendStatus() != SendStatus.SEND_OK) {
                        log.warn("评论点赞事件待重试，Broker 未确认发送成功");
                        return;
                    }
                    pending.remove(key, event);
                } catch (Exception exception) {
                    log.warn("发送评论点赞事件失败，保留在 outbox 稍后重试", exception);
                    return;
                }
            }
        } finally {
            redis.execute(RELEASE_LOCK, java.util.List.of(PUBLISH_LOCK_KEY), lockToken);
        }
    }
}
