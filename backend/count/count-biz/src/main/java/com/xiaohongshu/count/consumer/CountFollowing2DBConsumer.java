package com.xiaohongshu.count.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.common.util.JsonUtils;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.math.BigDecimal;
import org.springframework.transaction.annotation.Transactional;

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
        if (!Double.isFinite(consumeRatePerSecond) || consumeRatePerSecond <= 0) {
            throw new IllegalArgumentException("关注数入库消费速率必须为大于 0 的有限值");
        }
        this.consumeRateLimiter = RateLimiter.create(consumeRatePerSecond);
        this.userCountDOMapper = userCountDOMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(String body) {
        consumeRateLimiter.acquire();

        Map<String, Object> deltas = JsonUtils.fromJsonStringToMap(body);
        if (deltas == null || deltas.isEmpty()) {
            throw new IllegalArgumentException("关注数入库消息中的 userId → delta 为空");
        }

        Map<Long, Long> parsedDeltas = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : deltas.entrySet()) {
            long userId = parseUserId(entry.getKey());
            long delta = parseDelta(entry.getValue());
            parsedDeltas.merge(userId, delta, Long::sum);
        }
        if (parsedDeltas.isEmpty()) return;

        userCountDOMapper.insertMissingUsers(List.copyOf(parsedDeltas.keySet()));
        int affectedRows = userCountDOMapper.applyFollowingDeltas(parsedDeltas);
        log.info("关注数批量变更入库完成，userCount: {}, affectedRows: {}",
                parsedDeltas.size(), affectedRows);
    }

    private long parseUserId(String value) {
        try {
            long userId = Long.parseLong(value);
            if (userId <= 0) throw new IllegalArgumentException("userId 必须为正数");
            return userId;
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("关注数入库消息中的 userId 无效: " + value, failure);
        }
    }

    private long parseDelta(Object value) {
        if (!(value instanceof Number number)) {
            throw new IllegalArgumentException("关注数入库消息中的 delta 必须为整数");
        }
        try {
            return new BigDecimal(number.toString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException invalidInteger) {
            throw new IllegalArgumentException("关注数入库消息中的 delta 必须为整数");
        }
    }
}
