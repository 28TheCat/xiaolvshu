package com.xiaohongshu.count.consumer;

import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.count.constant.MQConstants;
import com.github.phantomthief.collection.BufferTrigger;
import com.github.phantomthief.collection.impl.MultiIntervalTriggerStrategy;
import com.github.phantomthief.collection.impl.SimpleBufferTrigger;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import static java.util.concurrent.TimeUnit.SECONDS;

/** 消费粉丝数计数事件，幂等写入 Redis，并批量发送计数增量供入库。 */
public class FollowUnfollowCountConsumer implements RocketMQListener<MessageExt> {

    private static final Logger log = LoggerFactory.getLogger(FollowUnfollowCountConsumer.class);
    static final String TOPIC = "CountFansTopic";
    private static final DefaultRedisScript<Long> UPDATE_FANS_COUNT = new DefaultRedisScript<>();

    static {
        UPDATE_FANS_COUNT.setLocation(new ClassPathResource("lua/update_fans_count.lua"));
        UPDATE_FANS_COUNT.setResultType(Long.class);
    }

    private final StringRedisTemplate redis;
    private final RocketMQTemplate rocketMQTemplate;
    private final BufferTrigger<FansCountDelta> deltaBuffer;

    public FollowUnfollowCountConsumer(StringRedisTemplate redis, RocketMQTemplate rocketMQTemplate) {
        this.redis = redis;
        this.rocketMQTemplate = rocketMQTemplate;
        this.deltaBuffer = SimpleBufferTrigger.<FansCountDelta, Map<Long, Long>>newBuilder()
                .triggerStrategy(new MultiIntervalTriggerStrategy().on(1, SECONDS, 1))
                .consumer(this::sendAggregatedDeltas)
                .setContainer(ConcurrentHashMap::new,
                        (Map<Long, Long> deltas, FansCountDelta delta) -> {
                            deltas.merge(delta.userId(), delta.delta(), Long::sum);
                            return true;
                        })
                .build();
    }

    @Override
    public void onMessage(MessageExt message) {
        if (MQConstants.TAG_FOLLOW.equals(message.getTags()) || MQConstants.TAG_UNFOLLOW.equals(message.getTags())) {
            return;
        }
        CountEvent event;
        try {
            event = JsonUtils.fromJsonString(
                    new String(message.getBody(), StandardCharsets.UTF_8), CountEvent.class);
        } catch (RuntimeException failure) {
            throw new IllegalArgumentException("粉丝数计数 MQ 消息 JSON 无效", failure);
        }
        if (event == null || event.userId() == null || event.userId() <= 0
                || event.targetUserId() == null || event.targetUserId() <= 0
                || event.userId().equals(event.targetUserId())
                || event.eventTime() == null || event.eventTime() <= 0
                || event.type() == null
                || (event.type() != 0 && event.type() != 1)) {
            throw new IllegalArgumentException("粉丝数计数 MQ 消息字段无效");
        }

        String fansKey = "count:fans:" + event.targetUserId();
        String relationVersionKey = "count:fans-event:" + event.userId() + ":" + event.targetUserId();
        Long result = redis.execute(UPDATE_FANS_COUNT,
                java.util.List.of(fansKey, relationVersionKey),
                Long.toString(event.eventTime()), Integer.toString(event.type()));
        if (result == null) {
            log.warn("粉丝数 Redis 脚本未返回结果，等待 RocketMQ 重投，msgId {}", message.getMsgId());
            throw new IllegalStateException("粉丝数 Redis 脚本未返回结果");
        }
        if (result != 0) {
            deltaBuffer.enqueue(new FansCountDelta(event.targetUserId(), result));
        }
    }

    private void sendAggregatedDeltas(Map<Long, Long> deltasByUserId) {
        if (deltasByUserId.isEmpty()) {
            return;
        }
        String payload = JsonUtils.toJsonString(deltasByUserId);
        rocketMQTemplate.syncSend(MQConstants.TOPIC_COUNT_FANS_SNAPSHOT_2_DB, payload);
        log.info("粉丝数聚合增量已发送入库 Topic，userCount: {}", deltasByUserId.size());
    }

    private record CountEvent(Long userId, Long targetUserId, Integer type, Long eventTime) {
    }

    private record FansCountDelta(Long userId, Long delta) {
    }
}
