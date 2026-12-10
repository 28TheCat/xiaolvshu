package com.xiaohongshu.dataalign.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.dataalign.constant.MQConstants;
import com.xiaohongshu.dataalign.model.dto.NoteOperateMqDTO;
import com.xiaohongshu.dataalign.service.NotePublishIncrementPersistence;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Persists daily publisher changes from note publish/delete events. */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_NOTE_OPERATE,
        consumerGroup = "xiaohongshu_data_align_today_note_publish_increment_db_group")
public class TodayNotePublishIncrementData2DBConsumer implements RocketMQListener<String> {
    private static final Logger log = LoggerFactory.getLogger(TodayNotePublishIncrementData2DBConsumer.class);
    private final ObjectMapper objectMapper;
    private final NotePublishIncrementPersistence persistence;

    public TodayNotePublishIncrementData2DBConsumer(ObjectMapper objectMapper,
            NotePublishIncrementPersistence persistence) {
        this.objectMapper = objectMapper;
        this.persistence = persistence;
    }

    @Override
    public void onMessage(String body) {
        try {
            NoteOperateMqDTO event = objectMapper.readValue(body, NoteOperateMqDTO.class);
            if (event == null || event.getCreatorId() == null || event.getCreatorId() <= 0
                    || event.getNoteId() == null || event.getNoteId() <= 0
                    || event.getType() == null || (event.getType() != 0 && event.getType() != 1)) {
                throw new IllegalArgumentException("笔记操作消息字段无效");
            }
            persistence.persist(event.getCreatorId());
            log.debug("笔记发布/删除日增量记录已持久化，creatorId={}，noteId={}，type={}",
                    event.getCreatorId(), event.getNoteId(), event.getType());
        } catch (Exception failure) {
            log.error("笔记发布/删除日增量记录持久化失败，消息将重试", failure);
            throw new IllegalStateException("笔记发布/删除日增量记录持久化失败", failure);
        }
    }
}
