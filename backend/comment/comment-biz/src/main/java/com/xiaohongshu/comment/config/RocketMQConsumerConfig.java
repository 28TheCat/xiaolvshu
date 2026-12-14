package com.xiaohongshu.comment.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.enums.CommentLevelEnum;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.bo.CommentBO;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.service.CommentBatchPersistenceService;
import com.xiaohongshu.comment.service.CommentWriteRateLimiter;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchAddCommentContentReqDTO;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;

/** RocketMQ 批量消费者配置。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class RocketMQConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(RocketMQConsumerConfig.class);

    @Bean
    CommentWriteRateLimiter commentWriteRateLimiter(
            @Value("${comment.persistence.max-inserts-per-second:500}") double maxInsertsPerSecond) {
        return new CommentWriteRateLimiter(maxInsertsPerSecond);
    }

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(prefix = "rocketmq.consumer", name = "enabled", havingValue = "true")
    DefaultMQPushConsumer commentBatchConsumer(
            ObjectMapper objectMapper,
            KeyValueFeignApi keyValueFeignApi,
            TCommentMapper commentMapper,
            CommentBatchPersistenceService commentBatchPersistenceService,
            CommentWriteRateLimiter commentWriteRateLimiter,
            StringRedisTemplate redisTemplate,
            @Value("${rocketmq.name-server}") String nameServer,
            @Value("${rocketmq.consumer.group}") String group,
            @Value("${rocketmq.consumer.topic}") String topic,
            @Value("${rocketmq.consumer.tag:*}") String tag,
            @Value("${rocketmq.consumer.batch-size:30}") int batchSize,
            @Value("${rocketmq.consumer.message-model:CLUSTERING}") String messageModel,
            @Value("${rocketmq.consumer.max-reconsume-times:16}") int maxReconsumeTimes)
            throws MQClientException {
        var consumer = new DefaultMQPushConsumer(group);
        consumer.setNamesrvAddr(nameServer);
        consumer.setMaxReconsumeTimes(maxReconsumeTimes);
        consumer.setConsumeMessageBatchMaxSize(batchSize);
        consumer.setMessageModel(MessageModel.valueOf(messageModel.trim().toUpperCase()));
        consumer.subscribe(topic, tag);
        consumer.registerMessageListener((MessageListenerConcurrently) (messages, context) -> {
            try {
                List<CommentDTO> comments = messages.stream()
                        .map(message -> deserialize(objectMapper, message))
                        .toList();
                List<AddCommentContentReqDTO> contents = comments.stream()
                        .filter(dto -> dto.getContent() != null && !dto.getContent().isBlank())
                        .map(dto -> new AddCommentContentReqDTO(
                                dto.getNoteId(), dto.getYearMonth(), dto.getContentId(), dto.getContent()))
                        .toList();
                List<CommentDTO> commentsWithIds = comments.stream()
                        .filter(comment -> comment.getCommentId() != null)
                        .toList();
                Set<Long> replyCommentIds = commentsWithIds.stream()
                        .map(CommentDTO::getReplyCommentId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                Map<Long, TComment> replyCommentById = replyCommentIds.isEmpty()
                        ? Map.of()
                        : commentMapper.selectByCommentIds(List.copyOf(replyCommentIds)).stream()
                                .collect(Collectors.toMap(TComment::getId, comment -> comment, (first, ignored) -> first));
                List<CommentBO> commentBOS = commentsWithIds.stream()
                        .map(comment -> toCommentBO(comment, replyCommentById))
                        .toList();
                List<TComment> commentRecords = commentBOS.stream()
                        .map(RocketMQConsumerConfig::toDataObject)
                        .toList();
                commentWriteRateLimiter.acquire(commentRecords.size());
                int insertedCount = commentBatchPersistenceService.persist(commentRecords);
                log.info("评论消息批次解析完成, messageCount: {}, commentCount: {}",
                        messages.size(), insertedCount);
                if (log.isDebugEnabled()) {
                    log.debug("评论业务对象关系摘要: {}", commentBOS.stream()
                            .map(comment -> "id=" + comment.getId() + ", level=" + comment.getLevel()
                                    + ", parentId=" + comment.getParentId()
                                    + ", replyCommentId=" + comment.getReplyCommentId())
                            .toList());
                }

                if (!contents.isEmpty()) {
                    var response = keyValueFeignApi.batchAddCommentContent(
                            new BatchAddCommentContentReqDTO(contents));
                    if (response == null || !response.isSuccess()) {
                        log.warn("批量写入评论正文失败, messageCount: {}", messages.size());
                        return ConsumeConcurrentlyStatus.RECONSUME_LATER;
                    }
                }
                syncNewTopLevelCommentsToRedis(commentsWithIds, redisTemplate);
                log.info("评论正文批量写入完成, messageCount: {}, contentCount: {}",
                        messages.size(), contents.size());
                return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
            } catch (Exception exception) {
                log.error("批量写入评论正文异常, messageCount: {}", messages.size(), exception);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        });
        consumer.start();
        return consumer;
    }

    private static void syncNewTopLevelCommentsToRedis(List<CommentDTO> comments, StringRedisTemplate redisTemplate) {
        Map<Long, List<CommentDTO>> byNote = comments.stream()
                .filter(comment -> comment.getNoteId() != null && comment.getCommentId() != null)
                .filter(comment -> comment.getReplyCommentId() == null
                        && (comment.getLevel() == null || comment.getLevel() == CommentLevelEnum.ONE.getCode()))
                .collect(Collectors.groupingBy(CommentDTO::getNoteId));
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/add_hot_comments.lua")));
        script.setResultType(Long.class);
        byNote.forEach((noteId, noteComments) -> {
            List<String> args = noteComments.stream()
                    .flatMap(comment -> java.util.stream.Stream.of(comment.getCommentId().toString(), "0"))
                    .toList();
            redisTemplate.execute(script, List.of(RedisKeyConstants.buildCommentListKey(noteId)), args.toArray());
        });
    }

    private static CommentDTO deserialize(ObjectMapper objectMapper, MessageExt message) {
        try {
            return objectMapper.readValue(message.getBody(), CommentDTO.class);
        } catch (Exception exception) {
            throw new IllegalArgumentException("评论消息格式无效, msgId=" + message.getMsgId(), exception);
        }
    }

    private static CommentBO toCommentBO(CommentDTO dto, Map<Long, TComment> replyCommentById) {
        String content = dto.getContent();
        boolean contentEmpty = Boolean.TRUE.equals(dto.getContentEmpty())
                || content == null || content.isBlank();
        String imageUrl = dto.getImageUrl() == null ? "" : dto.getImageUrl().strip();
        Byte level = dto.getLevel() == null ? CommentLevelEnum.ONE.getCode() : dto.getLevel();
        Long parentId = dto.getParentCommentId() == null ? 0L : dto.getParentCommentId();
        Long replyCommentId = 0L;
        Long replyUserId = dto.getReplyUserId() == null ? 0L : dto.getReplyUserId();

        if (dto.getReplyCommentId() != null) {
            level = CommentLevelEnum.TWO.getCode();
            replyCommentId = dto.getReplyCommentId();
            if (dto.getParentCommentId() == null || dto.getReplyUserId() == null) {
                TComment repliedTo = replyCommentById.get(dto.getReplyCommentId());
                if (repliedTo == null) {
                    throw new IllegalStateException("回复评论不存在: " + dto.getReplyCommentId());
                }
                parentId = Objects.equals(repliedTo.getLevel(), CommentLevelEnum.TWO.getCode())
                        ? repliedTo.getParentId() : repliedTo.getId();
                replyUserId = repliedTo.getUserId();
            }
        }

        return CommentBO.builder()
                .id(dto.getCommentId())
                .noteId(dto.getNoteId())
                .noteAuthorId(dto.getNoteAuthorId())
                .userId(dto.getCreatorId())
                .contentUuid(dto.getContentId())
                .content(contentEmpty ? null : content)
                .isContentEmpty(contentEmpty)
                .imageUrl(imageUrl)
                .level(level)
                .replyTotal(0L)
                .likeTotal(0L)
                .parentId(parentId)
                .replyCommentId(replyCommentId)
                .replyUserId(replyUserId)
                .isTop((byte) 0)
                .createTime(dto.getCreateTime())
                .updateTime(dto.getCreateTime())
                .build();
    }

    private static TComment toDataObject(CommentBO comment) {
        TComment row = new TComment();
        row.setId(comment.getId());
        row.setNoteId(comment.getNoteId());
        row.setNoteAuthorId(comment.getNoteAuthorId());
        row.setUserId(comment.getUserId());
        row.setContentUuid(comment.getContentUuid());
        row.setIsContentEmpty(comment.getIsContentEmpty());
        row.setImageUrl(comment.getImageUrl());
        row.setLevel(comment.getLevel());
        row.setReplyTotal(comment.getReplyTotal());
        row.setLikeTotal(comment.getLikeTotal());
        row.setParentId(comment.getParentId());
        row.setReplyCommentId(comment.getReplyCommentId());
        row.setReplyUserId(comment.getReplyUserId());
        row.setIsTop(comment.getIsTop());
        row.setCreateTime(comment.getCreateTime());
        row.setUpdateTime(comment.getUpdateTime());
        return row;
    }
}
