package com.xiaohongshu.comment.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.enums.CommentLevelEnum;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.mapper.TCommentLikeMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** 评论删除后的级联清理和计数校准。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
@RocketMQMessageListener(topic = MQConstants.TOPIC_DELETE_COMMENT,
        selectorExpression = MQConstants.TAG_DELETE_COMMENT,
        consumerGroup = "xiaohashu_group_" + MQConstants.TOPIC_DELETE_COMMENT,
        consumeThreadMax = 32)
public class DeleteCommentConsumer implements RocketMQListener<MessageExt> {

    private static final Logger log = LoggerFactory.getLogger(DeleteCommentConsumer.class);
    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ObjectMapper json;
    private final TCommentMapper commentMapper;
    private final TCommentLikeMapper commentLikeMapper;
    private final KeyValueFeignApi keyValueFeignApi;
    private final StringRedisTemplate redis;
    private final SendMqRetryHelper mq;
    private final RateLimiter rateLimiter = RateLimiter.create(1000D);

    public DeleteCommentConsumer(ObjectMapper json, TCommentMapper commentMapper,
                                 TCommentLikeMapper commentLikeMapper,
                                 KeyValueFeignApi keyValueFeignApi, StringRedisTemplate redis,
                                 org.springframework.beans.factory.ObjectProvider<SendMqRetryHelper> mqProvider) {
        this.json = json;
        this.commentMapper = commentMapper;
        this.commentLikeMapper = commentLikeMapper;
        this.keyValueFeignApi = keyValueFeignApi;
        this.redis = redis;
        this.mq = mqProvider.getIfAvailable();
    }

    @Override
    public void onMessage(MessageExt message) {
        rateLimiter.acquire();
        try {
            CommentDTO event = json.readValue(new String(message.getBody(), StandardCharsets.UTF_8), CommentDTO.class);
            if (event.getCommentId() == null || event.getNoteId() == null) {
                throw new IllegalArgumentException("删除评论事件缺少评论或笔记 ID");
            }
            CommentLevelEnum level = CommentLevelEnum.valueOf(event.getLevel());
            if (level == null) throw new IllegalArgumentException("删除评论事件层级无效");
            if (level == CommentLevelEnum.ONE) handleOneLevelComment(event);
            else handleTwoLevelComment(event);
        } catch (Exception failure) {
            throw new IllegalStateException("评论删除后续业务处理失败，等待 RocketMQ 重投", failure);
        }
    }

    private void handleOneLevelComment(CommentDTO event) {
        Long rootId = event.getCommentId();
        List<TComment> children = commentMapper.selectChildrenByParentId(rootId);
        removeCommentContents(children);
        List<Long> childIds = children.stream().map(TComment::getId).filter(Objects::nonNull).toList();
        if (!childIds.isEmpty()) commentLikeMapper.deleteByCommentIds(childIds);
        int deleted = childIds.isEmpty() ? 0 : commentMapper.deleteByIds(childIds);
        cleanCommentCaches(event, children, true);
        log.info("一级评论删除后续处理完成, commentId: {}, deletedChildCount: {}", rootId, deleted);
    }

    private void handleTwoLevelComment(CommentDTO event) {
        Long commentId = event.getCommentId();
        Long parentId = event.getParentCommentId();
        if (parentId == null || parentId <= 0) throw new IllegalArgumentException("二级评论缺少一级评论 ID");

        List<TComment> descendants = findReplyDescendants(commentId);
        removeCommentContents(descendants);
        if (!descendants.isEmpty()) {
            List<Long> descendantIds = descendants.stream().map(TComment::getId).toList();
            commentLikeMapper.deleteByCommentIds(descendantIds);
            commentMapper.deleteByIds(descendantIds);
        }

        // 以评论表为准校准，重复投递也不会重复扣减。
        Long actualCount = commentMapper.countChildCommentsByParentId(parentId);
        long childCount = actualCount == null ? 0L : actualCount;
        commentMapper.setChildCommentTotal(parentId, childCount);
        String countKey = RedisKeyConstants.buildCountCommentKey(parentId);
        if (Boolean.TRUE.equals(redis.hasKey(countKey))) {
            redis.opsForHash().put(countKey, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL,
                    Long.toString(childCount));
        }

        TComment parent = commentMapper.selectByPrimaryKey(parentId);
        cleanCommentCaches(event, descendants, false);
        redis.delete(RedisKeyConstants.buildCommentDetailKey(parentId));
        redis.delete(RedisKeyConstants.buildChildCommentListKey(parentId));
        if (parent != null) {
            // 失效一级评论热度排序缓存，下一次请求按当前 heat 重新构建列表。
            redis.delete(RedisKeyConstants.buildCommentListKey(parent.getNoteId()));
        }
        log.info("二级评论删除后续处理完成, commentId: {}, parentId: {}, deletedDescendantCount: {}, childTotal: {}",
                commentId, parentId, descendants.size(), childCount);
    }

    private List<TComment> findReplyDescendants(Long commentId) {
        List<TComment> descendants = new ArrayList<>();
        Set<Long> visited = new LinkedHashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        queue.add(commentId);
        while (!queue.isEmpty()) {
            Long current = queue.removeFirst();
            for (TComment reply : commentMapper.selectByReplyCommentId(current)) {
                if (reply.getId() != null && visited.add(reply.getId())) {
                    descendants.add(reply);
                    queue.addLast(reply.getId());
                }
            }
        }
        return descendants;
    }

    private void removeCommentContents(List<TComment> comments) {
        for (TComment comment : comments) {
            if (comment.getContentUuid() == null || comment.getContentUuid().isBlank()
                    || comment.getCreateTime() == null) continue;
            var response = keyValueFeignApi.deleteCommentContent(new DeleteCommentContentReqDTO(
                    comment.getNoteId(), comment.getCreateTime().format(YEAR_MONTH), comment.getContentUuid()));
            if (response == null || !response.isSuccess()) {
                throw new IllegalStateException("删除级联评论正文失败, commentId=" + comment.getId());
            }
        }
    }

    private void cleanCommentCaches(CommentDTO original, List<TComment> removed, boolean root) {
        String listKey = root ? RedisKeyConstants.buildChildCommentListKey(original.getCommentId())
                : RedisKeyConstants.buildChildCommentListKey(original.getParentCommentId());
        List<Object> ids = new ArrayList<>();
        ids.add(Long.toString(original.getCommentId()));
        removed.stream().map(TComment::getId).filter(Objects::nonNull).map(Object::toString).forEach(ids::add);
        if (!ids.isEmpty()) redis.opsForZSet().remove(listKey, ids.toArray());
        for (Object id : ids) {
            Long commentId = Long.valueOf(id.toString());
            redis.delete(RedisKeyConstants.buildCommentDetailKey(commentId));
            redis.delete(RedisKeyConstants.buildChildCommentDetailKey(commentId));
            redis.delete(RedisKeyConstants.buildCountCommentKey(commentId));
            if (mq != null && commentId != original.getCommentId()) {
                CommentDTO cacheEvent = CommentDTO.builder().commentId(commentId).build();
                mq.send(MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE, MQConstants.TAG_DELETE_COMMENT, cacheEvent);
            }
        }
    }
}
