package com.xiaohongshu.dataalign.consumer;

import com.xiaohongshu.dataalign.constant.MQConstants;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.dataalign.service.NoteLikeIncrementPersistence;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Consumes note-like events for today's data alignment. */
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_COUNT_NOTE_LIKE,
        consumerGroup = "xiaohongshu_data_align_today_note_like_increment_db_group",
        consumeMode = ConsumeMode.ORDERLY)
public class TodayNoteLikeIncrementData2DBConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(TodayNoteLikeIncrementData2DBConsumer.class);

    private final ObjectMapper objectMapper;
    private final NoteLikeIncrementPersistence persistence;

    public TodayNoteLikeIncrementData2DBConsumer(ObjectMapper objectMapper,
            NoteLikeIncrementPersistence persistence) {
        this.objectMapper = objectMapper;
        this.persistence = persistence;
    }

    @Override
    public void onMessage(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            JsonNode noteId = event.get("noteId");
            if (noteId == null || !noteId.canConvertToLong() || noteId.longValue() <= 0) {
                throw new IllegalArgumentException("点赞增量消息缺少有效的 noteId");
            }
            persistence.persist(noteId.longValue());
            log.debug("笔记点赞日增量记录已持久化，noteId={}", noteId.longValue());
        } catch (Exception failure) {
            log.error("笔记点赞日增量记录持久化失败，消息将重试", failure);
            throw new IllegalStateException("笔记点赞日增量记录持久化失败", failure);
        }
    }
}
