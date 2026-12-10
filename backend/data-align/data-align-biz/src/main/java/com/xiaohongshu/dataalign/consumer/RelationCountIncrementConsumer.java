package com.xiaohongshu.dataalign.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.dataalign.constant.MQConstants;
import com.xiaohongshu.dataalign.service.UserRelationCountIncrementPersistence;
import java.io.IOException;
import java.sql.SQLException;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.springframework.stereotype.Component;

/** Marks both users for reconciliation on the day their relation changed. */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_FOLLOW_UNFOLLOW,
        selectorExpression = MQConstants.FOLLOW_UNFOLLOW_TAGS,
        consumerGroup = "xiaohongshu_data_align_relation_event_increment_db_group")
public class RelationCountIncrementConsumer
        implements RocketMQListener<String>, RocketMQPushConsumerLifecycleListener {

    private final ObjectMapper objectMapper;
    private final UserRelationCountIncrementPersistence persistence;

    public RelationCountIncrementConsumer(ObjectMapper objectMapper,
            UserRelationCountIncrementPersistence persistence) {
        this.objectMapper = objectMapper;
        this.persistence = persistence;
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
    }

    @Override
    public void onMessage(String body) {
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (IOException failure) {
            throw new IllegalArgumentException("关注/取关消息不是有效 JSON", failure);
        }
        if (event == null || !event.isObject()) {
            throw new IllegalArgumentException("关注/取关消息必须是 JSON 对象");
        }
        long followerId = Long.parseLong(event.path("followerId").asText());
        long followedId = Long.parseLong(event.path("followedId").asText());
        JsonNode time = event.path("eventTime");
        if (followerId <= 0 || followedId <= 0 || followerId == followedId
                || !time.isIntegralNumber() || !time.canConvertToLong() || time.longValue() <= 0) {
            throw new IllegalArgumentException("关注/取关消息的用户 ID 或事件时间无效");
        }
        long eventTime = time.longValue();
        try {
            persistence.persist(followerId, followedId, eventTime);
        } catch (RuntimeException failure) {
            if (!isMissingTable(failure)) {
                throw failure;
            }
            // MySQL DDL commits implicitly. Run it only after the failed write transaction ends.
            persistence.ensureTables(followerId, followedId, eventTime);
            persistence.persist(followerId, followedId, eventTime);
        }
    }

    private static boolean isMissingTable(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && "42S02".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
