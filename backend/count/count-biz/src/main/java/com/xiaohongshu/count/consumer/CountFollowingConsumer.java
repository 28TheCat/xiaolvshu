package com.xiaohongshu.count.consumer;

import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.service.UserCountRedisWriter;
import com.github.phantomthief.collection.BufferTrigger;
import com.github.phantomthief.collection.impl.MultiIntervalTriggerStrategy;
import com.github.phantomthief.collection.impl.SimpleBufferTrigger;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import static java.util.concurrent.TimeUnit.SECONDS;

@Component
@RocketMQMessageListener(
        consumerGroup = "xiaohongshu_count_following_group",
        topic = MQConstants.TOPIC_FOLLOW_UNFOLLOW,
        selectorExpression = MQConstants.TAG_FOLLOW + " || " + MQConstants.TAG_UNFOLLOW,
        consumeMode = ConsumeMode.CONCURRENTLY,
        consumeThreadMax = 32)
public class CountFollowingConsumer implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {

    private static final Logger log = LoggerFactory.getLogger(CountFollowingConsumer.class);
    private final UserCountRedisWriter countRedisWriter;
    private final RocketMQTemplate rocketMQTemplate;
    private final BufferTrigger<FollowingCountDelta> deltaBuffer;

    public CountFollowingConsumer(UserCountRedisWriter countRedisWriter, RocketMQTemplate rocketMQTemplate) {
        this.countRedisWriter = countRedisWriter;
        this.rocketMQTemplate = rocketMQTemplate;
        this.deltaBuffer = SimpleBufferTrigger.<FollowingCountDelta, Map<Long, Long>>newBuilder()
                .triggerStrategy(new MultiIntervalTriggerStrategy().on(1, SECONDS, 1))
                .consumer(this::sendAggregatedDeltas)
                .setContainer(ConcurrentHashMap::new,
                        (Map<Long, Long> deltas, FollowingCountDelta delta) -> {
                            deltas.merge(delta.userId(), delta.delta(), Long::sum);
                            return true;
                        })
                .build();
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
    }

    @Override
    public void onMessage(MessageExt message) {
        var event = FollowCountEventParser.parse(message);
        UserCountRedisWriter.CountUpdateResult update = countRedisWriter.incrementFollowingWithDelta(event);
        log.debug("关注数计数已更新到 Redis，userId: {}, followingTotal: {}, delta: {}",
                event.getUserId(), update.total(), update.delta());

        if (update.delta() != 0) {
            deltaBuffer.enqueue(new FollowingCountDelta(event.getUserId(), update.delta()));
        }
    }

    private void sendAggregatedDeltas(Map<Long, Long> deltasByUserId) {
        if (deltasByUserId.isEmpty()) return;
        String payload = JsonUtils.toJsonString(deltasByUserId);
        rocketMQTemplate.syncSendOrderly(MQConstants.TOPIC_COUNT_FOLLOWING_2_DB, payload, "following-count");
        log.info("关注数聚合变更已发送入库 Topic，userCount: {}", deltasByUserId.size());
    }

    private record FollowingCountDelta(Long userId, Long delta) { }
}
