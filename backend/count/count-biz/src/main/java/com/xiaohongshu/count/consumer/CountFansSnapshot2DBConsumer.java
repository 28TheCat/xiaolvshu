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

/** Persists absolute fan-count snapshots emitted by the legacy consumer. */
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_COUNT_FANS_SNAPSHOT_2_DB,
        consumerGroup = "xiaohongshu_count_fans_snapshot_db_group",
        consumeMode = ConsumeMode.ORDERLY)
public class CountFansSnapshot2DBConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(CountFansSnapshot2DBConsumer.class);

    private final RateLimiter consumeRateLimiter;
    private final UserCountDOMapper userCountDOMapper;

    public CountFansSnapshot2DBConsumer(
            UserCountDOMapper userCountDOMapper,
            @Value("${count.fans-db.consume-rate-per-second:1000}") double consumeRatePerSecond) {
        if (!Double.isFinite(consumeRatePerSecond) || consumeRatePerSecond <= 0) {
            throw new IllegalArgumentException("粉丝数快照入库消费速率必须为大于 0 的有限值");
        }
        this.consumeRateLimiter = RateLimiter.create(consumeRatePerSecond);
        this.userCountDOMapper = userCountDOMapper;
    }

    @Override
    public void onMessage(String body) {
        consumeRateLimiter.acquire();
        CountSnapshot[] snapshots = JsonUtils.fromJsonString(body, CountSnapshot[].class);
        if (snapshots == null || snapshots.length == 0) {
            log.info("粉丝数快照入库消息没有计数项，跳过处理");
            return;
        }

        int affectedRows = 0;
        for (CountSnapshot snapshot : snapshots) {
            if (snapshot == null || snapshot.userId() == null || snapshot.userId() <= 0
                    || snapshot.fansCount() == null || snapshot.fansCount() < 0) {
                throw new IllegalArgumentException("粉丝数快照消息字段无效");
            }
            affectedRows += userCountDOMapper.insertOrUpdateFansSnapshotByUserId(
                    snapshot.userId(), snapshot.fansCount());
        }
        log.info("粉丝数快照入库完成，userCount: {}, affectedRows: {}", snapshots.length, affectedRows);
    }

    private record CountSnapshot(Long userId, Long fansCount) {
    }
}
