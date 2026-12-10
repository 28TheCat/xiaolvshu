package com.xiaohongshu.note.consumer;

import com.xiaohongshu.note.constant.MQConstants;
import com.xiaohongshu.note.service.NoteService;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Consumes cache invalidation messages and clears this instance's note cache. */
@Component
@ConditionalOnProperty(prefix = "rocketmq.consumer", name = "enabled", havingValue = "true")
@RocketMQMessageListener(
        consumerGroup = MQConstants.GROUP_DELETE_NOTE_LOCAL_CACHE,
        topic = MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE,
        messageModel = MessageModel.BROADCASTING)
public class DeleteNoteLocalCacheConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(DeleteNoteLocalCacheConsumer.class);

    private final NoteService noteService;

    public DeleteNoteLocalCacheConsumer(NoteService noteService) {
        this.noteService = noteService;
    }

    @Override
    public void onMessage(String body) {
        try {
            long noteId = Long.parseLong(body);
            noteService.deleteNoteLocalCache(noteId);
            log.info("广播失效笔记详情缓存, noteId: {}", noteId);
        } catch (NumberFormatException exception) {
            log.error("忽略无效的笔记缓存失效消息, body: {}", body, exception);
        }
    }
}
