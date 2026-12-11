package com.xiaohongshu.count.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.count.constant.MQConstants;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/** 与笔记关系写库消费者并行订阅事件，幂等更新 Redis 笔记点赞计数。 */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_NOTE_LIKE_UNLIKE,
        consumerGroup = "xiaohongshu_count_note_like_group",
        consumeMode = ConsumeMode.ORDERLY,
        consumeThreadMax = 32)
public class NoteLikeCountConsumer implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {
    private static final DefaultRedisScript<Long> UPDATE_COUNT = new DefaultRedisScript<>();

    static {
        UPDATE_COUNT.setLocation(new ClassPathResource("lua/update_note_like_count.lua"));
        UPDATE_COUNT.setResultType(Long.class);
    }

    private final ObjectMapper json;
    private final StringRedisTemplate redis;

    public NoteLikeCountConsumer(ObjectMapper json, StringRedisTemplate redis) {
        this.json = json;
        this.redis = redis;
    }

    @Override
    public void onMessage(MessageExt message) {
        try {
            NoteLikeEvent event = json.readValue(new String(message.getBody(), StandardCharsets.UTF_8), NoteLikeEvent.class);
            if (event.userId <= 0 || event.noteId <= 0 || event.action == null
                    || event.occurredAt <= 0 || event.sequence < 0) {
                throw new IllegalArgumentException("笔记点赞计数事件字段无效");
            }
            if (!"LIKE".equals(event.action) && !"UNLIKE".equals(event.action)) return;
            long orderingVersion = event.sequence > 0 ? event.sequence : event.occurredAt;
            Long result = redis.execute(UPDATE_COUNT,
                    List.of("count:note:like:" + event.noteId,
                            "count:note:like:state:" + event.noteId + ":" + event.userId),
                    event.eventId, event.action, Long.toString(orderingVersion));
            if (result == null) throw new IllegalStateException("笔记点赞计数 Redis 脚本未返回结果");
        } catch (Exception failure) {
            throw new IllegalStateException("笔记点赞计数事件处理失败，等待 MQ 重投", failure);
        }
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
    }

    private record NoteLikeEvent(String eventId, long userId, long noteId, String action,
            long occurredAt, long sequence) { }
}
