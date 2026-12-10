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
        consumerGroup = "xiaohongshu_count_fans_group",
        topic = MQConstants.TOPIC_FOLLOW_UNFOLLOW,
        selectorExpression = MQConstants.TAG_FOLLOW + " || " + MQConstants.TAG_UNFOLLOW,
        consumeMode = ConsumeMode.CONCURRENTLY,
        consumeThreadMax = 32)
public class CountFansConsumer implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {

    private static final Logger log = LoggerFactory.getLogger(CountFansConsumer.class);
    private final UserCountRedisWriter countRedisWriter;
    private final RocketMQTemplate rocketMQTemplate;
    private final BufferTrigger<FansCountDelta> snapshotBuffer;

    public CountFansConsumer(UserCountRedisWriter countRedisWriter, RocketMQTemplate rocketMQTemplate) {
        this.countRedisWriter = countRedisWriter;
        this.rocketMQTemplate = rocketMQTemplate;
        this.snapshotBuffer = SimpleBufferTrigger.<FansCountDelta, Map<Long, Long>>newBuilder()
                .triggerStrategy(new MultiIntervalTriggerStrategy().on(1, SECONDS, 1))
                .consumer(this::sendAggregatedSnapshots)
                .setContainer(ConcurrentHashMap::new,
                        (Map<Long, Long> snapshots, FansCountDelta delta) -> {
                    snapshots.merge(delta.userId(), delta.count(), Long::sum);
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
        UserCountRedisWriter.CountUpdateResult result = countRedisWriter.incrementFansWithDelta(event);
        log.debug("粉丝数计数已更新到 Redis，userId: {}, fansTotal: {}", event.getTargetUserId(), result.total());
        if (result.delta() != 0) {
            snapshotBuffer.enqueue(new FansCountDelta(event.getTargetUserId(), result.delta()));
        }
    }

    private void sendAggregatedSnapshots(Map<Long, Long> countsByUserId) {
        if (countsByUserId.isEmpty()) {
            return;
        }
        String payload = JsonUtils.toJsonString(countsByUserId);
        rocketMQTemplate.syncSendOrderly(MQConstants.TOPIC_COUNT_FANS_2_DB, payload, "fans-count");
        log.info("粉丝数聚合变更已发送入库 Topic，userCount: {}", countsByUserId.size());
    }

    private record FansCountDelta(Long userId, Long count) {
    }
}
