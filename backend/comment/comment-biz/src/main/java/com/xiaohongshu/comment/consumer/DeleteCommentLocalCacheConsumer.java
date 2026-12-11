package com.xiaohongshu.comment.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.service.CommentService;
import java.nio.charset.StandardCharsets;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 广播删除事件，让各评论服务实例清理自己的进程内缓存。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
@RocketMQMessageListener(topic = MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE,
        selectorExpression = MQConstants.TAG_DELETE_COMMENT,
        consumerGroup = "xiaohashu_group_" + MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE,
        messageModel = MessageModel.BROADCASTING)
public class DeleteCommentLocalCacheConsumer implements RocketMQListener<MessageExt> {

    private static final Logger log = LoggerFactory.getLogger(DeleteCommentLocalCacheConsumer.class);
    private final ObjectMapper json;
    private final CommentService commentService;

    public DeleteCommentLocalCacheConsumer(ObjectMapper json, CommentService commentService) {
        this.json = json;
        this.commentService = commentService;
    }

    @Override
    public void onMessage(MessageExt message) {
        try {
            CommentDTO event = json.readValue(new String(message.getBody(), StandardCharsets.UTF_8), CommentDTO.class);
            if (event.getCommentId() == null) throw new IllegalArgumentException("评论 ID 不能为空");
            Long cacheId = event.getLevel() != null && event.getLevel() == 1
                    ? event.getParentCommentId() : event.getCommentId();
            if (cacheId == null) throw new IllegalArgumentException("评论缓存 ID 不能为空");
            commentService.deleteCommentLocalCache(cacheId);
            log.info("评论本地缓存已清理, commentId: {}", cacheId);
        } catch (Exception failure) {
            throw new IllegalStateException("清理评论本地缓存失败，等待 RocketMQ 重投", failure);
        }
    }
}
