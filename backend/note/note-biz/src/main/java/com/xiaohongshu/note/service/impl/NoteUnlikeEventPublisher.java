package com.xiaohongshu.note.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.note.constant.MQConstants;
import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import java.io.IOException;
import java.util.Set;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 使用 Spring Retry 转发 Redis outbox，收到 Broker 确认后移除。 */
@Component
public class NoteUnlikeEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(NoteUnlikeEventPublisher.class);
    private static final int BATCH_SIZE = 32;
    private static final long SEND_TIMEOUT_MS = 3000L;

    private final StringRedisTemplate redis;
    private final ObjectProvider<RocketMQTemplate> producer;
    private final RetryTemplate retryTemplate;
    private final ObjectMapper json;

    public NoteUnlikeEventPublisher(StringRedisTemplate redis, ObjectProvider<RocketMQTemplate> producer,
                                    RetryTemplate retryTemplate, ObjectMapper json) {
        this.redis = redis;
        this.producer = producer;
        this.retryTemplate = retryTemplate;
        this.json = json;
    }

    @Scheduled(fixedDelayString = "${note.unlike.publish-interval-ms:1000}")
    public void publishPending() {
        RocketMQTemplate mq = producer.getIfAvailable();
        if (mq == null) {
            return;
        }

        String key = RedisKeyConstants.NOTE_LIKE_UNLIKE_OUTBOX_KEY;
        ZSetOperations<String, String> pending = redis.opsForZSet();
        Set<ZSetOperations.TypedTuple<String>> events = pending.rangeWithScores(key, 0, BATCH_SIZE - 1);
        if (events == null) {
            return;
        }
        for (ZSetOperations.TypedTuple<String> queued : events) {
            try {
                String queuedEvent = queued.getValue();
                NoteUnlikeEvent noteEvent = json.readValue(queuedEvent, NoteUnlikeEvent.class);
                String eventBody = queuedEvent;
                if (noteEvent.sequence() == 0 && queued.getScore() != null) {
                    noteEvent = new NoteUnlikeEvent(noteEvent.eventId(), noteEvent.userId(), noteEvent.noteId(),
                            noteEvent.action(), noteEvent.occurredAt(), queued.getScore().longValue());
                    eventBody = json.writeValueAsString(noteEvent);
                }
                String finalEventBody = eventBody;
                String shardingKey = Long.toString(noteEvent.noteId());
                SendResult result = retryTemplate.execute(context ->
                        mq.syncSendOrderly(MQConstants.TOPIC_NOTE_LIKE_UNLIKE, finalEventBody,
                                shardingKey, SEND_TIMEOUT_MS));
                if (result.getSendStatus() != SendStatus.SEND_OK) {
                    log.warn("笔记点赞事件待重试，Broker 发送状态: {}", result.getSendStatus());
                    return;
                }
                pending.remove(key, queuedEvent);
            } catch (IOException | RuntimeException exception) {
                log.warn("发送或确认笔记点赞事件失败，稍后重试", exception);
                return;
            }
        }
    }
}
