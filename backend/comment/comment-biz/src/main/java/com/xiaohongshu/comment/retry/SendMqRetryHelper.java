package com.xiaohongshu.comment.retry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.task.TaskExecutor;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 使用独立线程和 RetryTemplate 发送 RocketMQ 消息。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class SendMqRetryHelper {

    private static final Logger log = LoggerFactory.getLogger(SendMqRetryHelper.class);

    private final DefaultMQProducer producer;
    private final ObjectMapper objectMapper;
    private final RetryTemplate retryTemplate;
    private final TaskExecutor mqExecutor;
    private final StringRedisTemplate redis;
    private static final String OUTBOX_KEY = "comment:mq:send:outbox";
    private static final String OUTBOX_LEASE_PREFIX = "comment:mq:send:outbox:lease:";
    private static final int OUTBOX_BATCH_SIZE = 32;
    private static final Duration OUTBOX_LEASE_DURATION = Duration.ofMinutes(5);
    private static final DefaultRedisScript<Long> RELEASE_LEASE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    public SendMqRetryHelper(DefaultMQProducer producer, ObjectMapper objectMapper,
                             RetryTemplate retryTemplate,
                             @Qualifier("mqExecutor") TaskExecutor mqExecutor,
                             StringRedisTemplate redis) {
        this.producer = producer;
        this.objectMapper = objectMapper;
        this.retryTemplate = retryTemplate;
        this.mqExecutor = mqExecutor;
        this.redis = redis;
    }

    /** 异步发送评论消息；异步回调失败后交由独立线程通过 RetryTemplate 重试。 */
    public void send(String topic, String tag, CommentDTO publishCommentMqDTO) {
        log.info("==> 开始异步发送 MQ, Topic: {}, Tag: {}, publishCommentMqDTO: {}",
                topic, tag, publishCommentMqDTO);
        mqExecutor.execute(() -> {
            try {
                byte[] body = objectMapper.writeValueAsBytes(publishCommentMqDTO);
                Message message = new Message(topic, tag, body);
                producer.send(message, new SendCallback() {
                    @Override
                    public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                        log.info("MQ 异步发送成功, Topic: {}, Tag: {}, msgId: {}",
                                topic, tag, sendResult.getMsgId());
                    }

                    @Override
                    public void onException(Throwable cause) {
                        log.warn("MQ 异步发送失败，转入自定义重试, Topic: {}, Tag: {}", topic, tag, cause);
                        mqExecutor.execute(() -> retrySend(topic, tag, message, publishCommentMqDTO, cause));
                    }
                });
            } catch (Exception e) {
                log.error("MQ 异步发送初始化失败, Topic: {}, Tag: {}", topic, tag, e);
                retrySend(topic, tag, null, publishCommentMqDTO, e);
            }
        });
    }

    private void retrySend(String topic, String tag, Message originalMessage, CommentDTO publishCommentMqDTO,
                           Throwable firstFailure) {
        try {
            retryTemplate.execute(context -> {
                Message message = originalMessage;
                if (message == null) {
                    message = new Message(topic, tag, objectMapper.writeValueAsBytes(publishCommentMqDTO));
                }
                producer.send(message);
                return null;
            });
            log.info("MQ 重试发送成功, Topic: {}, Tag: {}", topic, tag);
        } catch (Exception retryFailure) {
            retryFailure.addSuppressed(firstFailure);
            fallback(topic, tag, publishCommentMqDTO, retryFailure);
        }
    }

    /** 持久化失败消息，交由定时补偿任务重放。 */
    private void fallback(String topic, String tag, CommentDTO publishCommentMqDTO, Exception cause) {
        try {
            PendingMessage pending = new PendingMessage(UUID.randomUUID().toString(), topic, tag,
                    objectMapper.writeValueAsString(publishCommentMqDTO));
            String value = objectMapper.writeValueAsString(pending);
            redis.opsForZSet().add(OUTBOX_KEY, value, System.currentTimeMillis());
            log.error("MQ 多次发送失败，已写入 Redis 补偿队列, Topic: {}, Tag: {}, eventId: {}",
                    topic, tag, pending.eventId(), cause);
        } catch (Exception persistenceFailure) {
            persistenceFailure.addSuppressed(cause);
            log.error("MQ 发送重试耗尽且补偿记录写入失败, Topic: {}, Tag: {}, payload: {}",
                    topic, tag, publishCommentMqDTO, persistenceFailure);
        }
    }

    @Scheduled(fixedDelayString = "${retry.outbox-poll-interval:5000}")
    public void replayPending() {
        ZSetOperations<String, String> pending = redis.opsForZSet();
        Set<String> events = pending.range(OUTBOX_KEY, 0, OUTBOX_BATCH_SIZE - 1);
        if (events == null || events.isEmpty()) return;
        for (String value : events) {
            String leaseToken = UUID.randomUUID().toString();
            String leaseKey;
            try {
                PendingMessage event = objectMapper.readValue(value, PendingMessage.class);
                leaseKey = OUTBOX_LEASE_PREFIX + event.eventId();
                Boolean claimed = redis.opsForValue().setIfAbsent(leaseKey, leaseToken, OUTBOX_LEASE_DURATION);
                if (!Boolean.TRUE.equals(claimed)) {
                    continue;
                }
                retryTemplate.execute(context -> {
                    byte[] body = objectMapper.writeValueAsBytes(
                            objectMapper.readValue(event.payload(), CommentDTO.class));
                    producer.send(new Message(event.topic(), event.tag(), body));
                    return null;
                });
                pending.remove(OUTBOX_KEY, value);
                log.info("MQ 补偿发送成功, Topic: {}, Tag: {}, eventId: {}",
                        event.topic(), event.tag(), event.eventId());
            } catch (Exception exception) {
                log.warn("MQ 补偿发送仍失败，保留记录稍后重试", exception);
            } finally {
                try {
                    PendingMessage event = objectMapper.readValue(value, PendingMessage.class);
                    leaseKey = OUTBOX_LEASE_PREFIX + event.eventId();
                    redis.execute(RELEASE_LEASE, List.of(leaseKey), leaseToken);
                } catch (Exception releaseFailure) {
                    log.warn("MQ 补偿租约释放失败，等待租约过期后重试", releaseFailure);
                }
            }
        }
    }

    private record PendingMessage(String eventId, String topic, String tag, String payload) {}
}
