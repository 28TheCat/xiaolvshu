package com.xiaohongshu.count.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.mapper.UserCountDOMapper;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Consumes aggregated fan-count deltas and upserts them into t_user_count. */
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_COUNT_FANS_2_DB,
        consumerGroup = "xiaohongshu_count_fans_db_group",
        consumeMode = ConsumeMode.ORDERLY)
public class CountFans2DBConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(CountFans2DBConsumer.class);

    private final RateLimiter consumeRateLimiter;
    private final UserCountDOMapper userCountDOMapper;

    public CountFans2DBConsumer(
            UserCountDOMapper userCountDOMapper,
            @Value("${count.fans-db.consume-rate-per-second:1000}") double consumeRatePerSecond) {
        this.consumeRateLimiter = CountDeltaMessageParser.createRateLimiter(consumeRatePerSecond, "粉丝");
        this.userCountDOMapper = userCountDOMapper;
    }

    @Override
    public void onMessage(String body) {
        // Get a permit before parsing or writing the message.
        consumeRateLimiter.acquire();

        Map<Long, Long> deltas = CountDeltaMessageParser.parse(body, "粉丝");
        if (deltas.isEmpty()) {
            log.info("粉丝数入库消息没有计数项，跳过处理");
            return;
        }

        int affectedRows = userCountDOMapper.applyFansDeltas(deltas);
        log.info("粉丝数聚合变更批量入库完成，userCount: {}, affectedRows: {}",
                deltas.size(), affectedRows);
    }

}
