package com.xiaohongshu.userrelation.service;

import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.support.MessageBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Retries relation events retained in Redis until RocketMQ confirms them. */
@Component
public class RelationMqOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(RelationMqOutboxPublisher.class);
    private static final int BATCH_SIZE = 32;

    private static final long SEND_TIMEOUT_MS = 3000;
    private static final Duration LEASE = Duration.ofSeconds(30);
    private static final String OUTBOX = RedisKeyConstants.RELATION_MQ_OUTBOX_KEY;
    private static final String LEASE_KEY = OUTBOX + ":publisher-lease";

    private static final DefaultRedisScript<Long> RENEW = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            return redis.call('PEXPIRE', KEYS[1], ARGV[2])
            """, Long.class);
    private static final DefaultRedisScript<Long> ACK = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            return redis.call('ZREM', KEYS[2], ARGV[2])
            """, Long.class);
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            return redis.call('DEL', KEYS[1])
            """, Long.class);

    private final StringRedisTemplate redis;
    private final RocketMQTemplate rocketMQTemplate;
    private final RetryTemplate retryTemplate;

    public RelationMqOutboxPublisher(StringRedisTemplate redis, RocketMQTemplate rocketMQTemplate,
                                     RetryTemplate retryTemplate) {
        this.redis = redis;
        this.rocketMQTemplate = rocketMQTemplate;
        this.retryTemplate = retryTemplate;
    }

    @Scheduled(fixedDelayString = "${user-relation.mq.outbox-poll-interval-ms:1000}")
    public void publishPending() {
        String token = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(LEASE_KEY, token, LEASE))) return;

        try {
            ZSetOperations<String, String> pending = redis.opsForZSet();
            Set<String> events = pending.range(OUTBOX, 0, BATCH_SIZE - 1);
            if (events == null) return;
            for (String event : events) {
                send(event, token);
                if (!Long.valueOf(1).equals(redis.execute(ACK, List.of(LEASE_KEY, OUTBOX), token, event))) return;
            }
        } catch (RuntimeException failure) {
            log.warn("关系 MQ outbox 发送或确认失败，等待下次扫描", failure);
        } finally {
            redis.execute(RELEASE, List.of(LEASE_KEY), token);
        }
    }

    private void send(String event, String token) {
        Map<String, Object> data = JsonUtils.fromJsonStringToMap(event);
        String destination = (String) data.get("destination");
        String orderKey = (String) data.get("orderKey");
        FollowUserMqDTO payload = JsonUtils.fromJsonString((String) data.get("payload"), FollowUserMqDTO.class);
        if (payload.getEventId() == null) {
            payload.setEventId((String) data.get("eventId"));
        }
        payload.ensureEventId(destination.substring(destination.indexOf(':') + 1));

        var message = MessageBuilder.withPayload(JsonUtils.toJsonString(payload))
                .setHeader(RocketMQHeaders.KEYS, payload.getEventId()).build();
        retryTemplate.execute(context -> {
            Long renewed = redis.execute(RENEW, List.of(LEASE_KEY), token, Long.toString(LEASE.toMillis()));
            if (!Long.valueOf(1).equals(renewed)) {
                context.setExhaustedOnly();
                throw new IllegalStateException("关系 MQ outbox 发布租约已失效");
            }
            var result = rocketMQTemplate.syncSendOrderly(destination, message, orderKey, SEND_TIMEOUT_MS);
            if (result == null || result.getSendStatus() != SendStatus.SEND_OK) {
                throw new IllegalStateException("RocketMQ 未确认关系事件 " + payload.getEventId());
            }
            return result;
        });
    }
}
