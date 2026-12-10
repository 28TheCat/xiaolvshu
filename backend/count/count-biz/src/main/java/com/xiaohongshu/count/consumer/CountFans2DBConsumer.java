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
        if (!Double.isFinite(consumeRatePerSecond) || consumeRatePerSecond <= 0) {
            throw new IllegalArgumentException("粉丝数入库消费速率必须为大于 0 的有限值");
        }
        this.consumeRateLimiter = RateLimiter.create(consumeRatePerSecond);
        this.userCountDOMapper = userCountDOMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(String body) {
        // Get a permit before parsing or writing the message.
        consumeRateLimiter.acquire();

        Map<String, Object> countsByUserId = JsonUtils.fromJsonStringToMap(body);
        if (countsByUserId == null || countsByUserId.isEmpty()) {
            log.info("粉丝数入库消息没有计数项，跳过处理");
            return;
        }

        Map<Long, Long> deltas = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : countsByUserId.entrySet()) {
            Long userId = parseUserId(entry.getKey());
            Long delta = parseCount(entry.getValue());
            deltas.merge(userId, delta, Long::sum);
        }
        if (deltas.isEmpty()) return;

        userCountDOMapper.insertMissingUsers(List.copyOf(deltas.keySet()));
        int affectedRows = userCountDOMapper.applyFansDeltas(deltas);
        log.info("粉丝数聚合变更批量入库完成，userCount: {}, affectedRows: {}",
                deltas.size(), affectedRows);
    }

    private Long parseUserId(String value) {
        try {
            long userId = Long.parseLong(value);
            if (userId <= 0) {
                throw new IllegalArgumentException("用户计数消息中的 userId 必须为正数");
            }
            return userId;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("用户计数消息中的 userId 无效: " + value, exception);
        }
    }

    private Long parseCount(Object value) {
        if (!(value instanceof Number number)) {
            throw new IllegalArgumentException("用户计数消息中的 count 必须为整数");
        }
        try {
            return new BigDecimal(number.toString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException invalidInteger) {
            throw new IllegalArgumentException("用户计数消息中的 count 必须为整数");
        }
    }
}
