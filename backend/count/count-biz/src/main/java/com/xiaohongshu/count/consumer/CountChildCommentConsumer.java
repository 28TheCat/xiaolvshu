package com.xiaohongshu.count.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.phantomthief.collection.BufferTrigger;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.constant.RedisKeyConstants;
import com.xiaohongshu.count.service.ChildCommentCountService;
import com.xiaohongshu.count.service.ChildCommentCountService.ChildCommentCountEvent;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;

/** 聚合消费评论发布事件，幂等累加一级评论下的二级评论数。 */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_PUBLISH_COMMENT,
        selectorExpression = MQConstants.TAG_PUBLISH_COMMENT,
        consumerGroup = "xiaohongshu_count_child_comment_group")
public class CountChildCommentConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(CountChildCommentConsumer.class);

    private final ObjectMapper json;
    private final ChildCommentCountService countService;
    private final StringRedisTemplate redis;
    private final BufferTrigger<ChildCommentCountEvent> bufferTrigger;

    public CountChildCommentConsumer(ObjectMapper json,
                                     ChildCommentCountService countService,
                                     StringRedisTemplate redis) {
        this.json = json;
        this.countService = countService;
        this.redis = redis;
        this.bufferTrigger = BufferTrigger.<ChildCommentCountEvent>batchBlocking()
                .bufferSize(50_000)
                .batchSize(1_000)
                .linger(Duration.ofSeconds(1))
                .setConsumerEx(this::consumeBatch)
                .build();
    }

    @Override
    public void onMessage(String body) {
        try {
            ChildCommentCountEvent event = json.readValue(body, ChildCommentCountEvent.class);
            if (event.level() == null) {
                throw new IllegalArgumentException("评论层级不能为空");
            }
            if (event.level() == 0) {
                return;
            }
            if (event.level() != 1) {
                throw new IllegalArgumentException("评论层级无效: " + event.level());
            }
            bufferTrigger.enqueue(event);
        } catch (Exception failure) {
            throw new IllegalStateException("二级评论计数消息解析失败，等待 RocketMQ 重投", failure);
        }
    }

    private void consumeBatch(List<ChildCommentCountEvent> events) {
        log.info("二级评论计数批次开始, eventCount: {}", events.size());
        Map<Long, Long> totals = countService.apply(events);
        for (Map.Entry<Long, Long> entry : totals.entrySet()) {
            String key = RedisKeyConstants.buildCountCommentKey(entry.getKey());
            if (Boolean.TRUE.equals(redis.hasKey(key))) {
                redis.opsForHash().put(key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL,
                        Objects.toString(entry.getValue()));
            }
        }
        log.info("二级评论计数批次完成, parentCount: {}, eventCount: {}", totals.size(), events.size());
    }
}
