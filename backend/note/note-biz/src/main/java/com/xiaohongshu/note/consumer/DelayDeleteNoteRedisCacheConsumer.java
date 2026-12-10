package com.xiaohongshu.note.consumer;

import com.xiaohongshu.note.constant.MQConstants;
import com.xiaohongshu.note.service.NoteDetailCache;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Consumes delayed messages and evicts the updated note's Redis cache. */
@Component
@ConditionalOnProperty(prefix = "rocketmq.consumer", name = "enabled", havingValue = "true")
@RocketMQMessageListener(
        consumerGroup = MQConstants.GROUP_DELAY_DELETE_NOTE_REDIS_CACHE,
        topic = MQConstants.TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE,
        messageModel = MessageModel.BROADCASTING)
public class DelayDeleteNoteRedisCacheConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(DelayDeleteNoteRedisCacheConsumer.class);

    private final NoteDetailCache detailCache;
    private final RocketMQTemplate rocketMQTemplate;

    public DelayDeleteNoteRedisCacheConsumer(NoteDetailCache detailCache, RocketMQTemplate rocketMQTemplate) {
        this.detailCache = detailCache;
        this.rocketMQTemplate = rocketMQTemplate;
    }

    @Override
    public void onMessage(String body) {
        try {
            long noteId = Long.parseLong(body);
            detailCache.evictRedis(noteId);
            rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, Long.toString(noteId));
            log.info("延时删除笔记详情 Redis 缓存并广播清除本地缓存, noteId: {}", noteId);
        } catch (NumberFormatException exception) {
            log.error("忽略无效的笔记延时缓存删除消息, body: {}", body, exception);
        }
    }
}
