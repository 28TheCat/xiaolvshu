package com.xiaohongshu.count.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.phantomthief.collection.BufferTrigger;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.constant.RedisKeyConstants;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/** 聚合消费评论点赞事件，按用户最终状态幂等更新已缓存的 Redis 点赞数。 */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_COMMENT_LIKE_UNLIKE,
        consumerGroup = "xiaohongshu_count_comment_like_group",
        consumeMode = ConsumeMode.ORDERLY, consumeThreadMax = 32)
public class CountCommentLikeConsumer implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {
    private static final Logger log = LoggerFactory.getLogger(CountCommentLikeConsumer.class);
    private static final DefaultRedisScript<Long> APPLY_EVENTS = new DefaultRedisScript<>();
    static {
        APPLY_EVENTS.setLocation(new ClassPathResource("lua/update_comment_like_count.lua"));
        APPLY_EVENTS.setResultType(Long.class);
    }

    private final ObjectMapper json;
    private final StringRedisTemplate redis;
    private final BufferTrigger<CommentLikeEvent> buffer;

    public CountCommentLikeConsumer(ObjectMapper json, StringRedisTemplate redis) {
        this.json = json;
        this.redis = redis;
        this.buffer = BufferTrigger.<CommentLikeEvent>batchBlocking()
                .bufferSize(50_000).batchSize(1_000).linger(Duration.ofSeconds(1))
                .setConsumerEx(this::consumeBatch).build();
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
    }

    @Override
    public void onMessage(MessageExt message) {
        try {
            CommentLikeEvent event = json.readValue(message.getBody(), CommentLikeEvent.class);
            if (event.eventId() == null || event.userId() <= 0 || event.commentId() <= 0
                    || event.action() == null || event.occurredAt() <= 0) {
                throw new IllegalArgumentException("评论点赞计数事件字段无效");
            }
            buffer.enqueue(event);
        } catch (Exception failure) {
            throw new IllegalStateException("评论点赞计数事件解析失败，等待 RocketMQ 重投", failure);
        }
    }

    private void consumeBatch(List<CommentLikeEvent> events) {
        java.util.Map<Long, java.util.List<String>> byComment = new java.util.LinkedHashMap<>();
        for (CommentLikeEvent event : events) {
            List<String> args = byComment.computeIfAbsent(event.commentId(), ignored -> new java.util.ArrayList<>());
            args.add(Long.toString(event.userId()));
            args.add(event.action() == Action.LIKE ? "1" : "0");
        }
        for (var entry : byComment.entrySet()) {
            Long delta = redis.execute(APPLY_EVENTS,
                    List.of(RedisKeyConstants.buildCommentLikeStateKey(entry.getKey()),
                            RedisKeyConstants.buildCountCommentKey(entry.getKey())),
                    entry.getValue().toArray());
            if (delta == null) throw new IllegalStateException("评论点赞 Redis 脚本未返回结果");
            log.debug("评论点赞计数批量更新, commentId: {}, eventCount: {}, delta: {}",
                    entry.getKey(), entry.getValue().size() / 2, delta);
        }
    }

    private record CommentLikeEvent(UUID eventId, long userId, long commentId, Action action, long occurredAt) { }
    private enum Action { LIKE, UNLIKE }
}
