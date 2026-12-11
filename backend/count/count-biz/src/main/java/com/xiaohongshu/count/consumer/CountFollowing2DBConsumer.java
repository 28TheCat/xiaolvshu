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

/** Consumes following events and applies their count delta to t_user_count. */
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_COUNT_FOLLOWING_2_DB,
        consumerGroup = "xiaohongshu_count_following_db_group",
        consumeMode = ConsumeMode.ORDERLY)
public class CountFollowing2DBConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(CountFollowing2DBConsumer.class);

    private final RateLimiter consumeRateLimiter;
    private final UserCountDOMapper userCountDOMapper;

    public CountFollowing2DBConsumer(
            UserCountDOMapper userCountDOMapper,
            @Value("${count.following-db.consume-rate-per-second:1000}") double consumeRatePerSecond) {
        this.consumeRateLimiter = CountDeltaMessageParser.createRateLimiter(consumeRatePerSecond, "关注");
        this.userCountDOMapper = userCountDOMapper;
    }

    @Override
    public void onMessage(String body) {
        consumeRateLimiter.acquire();

        Map<Long, Long> parsedDeltas = CountDeltaMessageParser.parse(body, "关注");
        if (parsedDeltas.isEmpty()) {
            throw new IllegalArgumentException("关注数入库消息中的 userId → delta 为空");
        }

        int affectedRows = userCountDOMapper.applyFollowingDeltas(parsedDeltas);
        log.info("关注数批量变更入库完成，userCount: {}, affectedRows: {}",
                parsedDeltas.size(), affectedRows);
    }

}
