package com.xiaohongshu.count.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.service.NoteCommentCountService;
import java.nio.charset.StandardCharsets;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 异步消费评论发布事件并持久化笔记评论总数。 */
@Component
@RocketMQMessageListener(topic = MQConstants.TOPIC_PUBLISH_COMMENT,
        selectorExpression = MQConstants.TAG_PUBLISH_COMMENT,
        consumerGroup = "xiaohongshu_count_note_comment_group",
        consumeMode = ConsumeMode.CONCURRENTLY,
        consumeThreadMax = 32)
public class NoteCommentCountConsumer
        implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {

    private static final Logger log = LoggerFactory.getLogger(NoteCommentCountConsumer.class);

    private final ObjectMapper json;
    private final NoteCommentCountService countService;

    public NoteCommentCountConsumer(ObjectMapper json, NoteCommentCountService countService) {
        this.json = json;
        this.countService = countService;
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
    }

    @Override
    public void onMessage(MessageExt message) {
        try {
            CommentPublishedEvent event = json.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8), CommentPublishedEvent.class);
            countService.applyComment(event.contentId(), event.noteId());
            log.debug("笔记评论总数已更新，noteId: {}", event.noteId());
        } catch (Exception failure) {
            throw new IllegalStateException("笔记评论计数事件处理失败，等待 RocketMQ 重投", failure);
        }
    }

    private record CommentPublishedEvent(Long noteId, String contentId) { }
}
