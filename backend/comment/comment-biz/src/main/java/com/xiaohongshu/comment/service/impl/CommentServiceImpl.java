package com.xiaohongshu.comment.service.impl;

import com.xiaohongshu.comment.enums.ResponseCodeEnum;
import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 评论业务实现。 */
@Service
public class CommentServiceImpl implements CommentService {

    private final TCommentMapper commentMapper;
    private final ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider;
    private final KeyValueFeignApi keyValueFeignApi;
    private final UserFeignApi userFeignApi;
    private final StringRedisTemplate redisTemplate;

    public CommentServiceImpl(TCommentMapper commentMapper,
                              ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider,
                              KeyValueFeignApi keyValueFeignApi,
                              UserFeignApi userFeignApi,
                              StringRedisTemplate redisTemplate) {
        this.commentMapper = commentMapper;
        this.sendMqRetryHelperProvider = sendMqRetryHelperProvider;
        this.keyValueFeignApi = keyValueFeignApi;
        this.userFeignApi = userFeignApi;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional
    public void publishComment(PublishCommentRequest request) {
        String content = request.content() == null ? null : request.content().strip();
        String imageUrl = request.imageUrl() == null ? null : request.imageUrl().strip();
        boolean contentEmpty = content == null || content.isEmpty();
        boolean imageEmpty = imageUrl == null || imageUrl.isEmpty();

        if (contentEmpty && imageEmpty) {
            throw new BizException(ResponseCodeEnum.COMMENT_CONTENT_EMPTY);
        }

        TComment comment = new TComment();
        comment.setNoteId(request.noteId());
        comment.setUserId(UserContext.requireUserId());
        comment.setContentUuid(UUID.randomUUID().toString());
        comment.setCreateTime(LocalDateTime.now());
        comment.setIsContentEmpty(contentEmpty);
        comment.setImageUrl(imageEmpty ? null : imageUrl);
        comment.setLevel((byte) 0);
        comment.setReplyTotal(0L);
        comment.setLikeTotal(0L);
        comment.setParentId(0L);
        if (request.replyCommentId() != null) {
            TComment repliedTo = commentMapper.selectByPrimaryKey(request.replyCommentId());
            if (repliedTo == null) {
                throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
            }
            comment.setLevel((byte) 1);
            comment.setParentId(repliedTo.getParentId() == null || repliedTo.getParentId() == 0L
                    ? repliedTo.getId() : repliedTo.getParentId());
            comment.setReplyCommentId(repliedTo.getId());
            comment.setReplyUserId(repliedTo.getUserId());
        }

        commentMapper.insertSelective(comment);
        if (comment.getLevel() != null && comment.getLevel() == 1) {
            commentMapper.incrementChildCommentTotal(comment.getParentId());
            Long parentCommentId = comment.getParentId();
            Runnable incrementCachedChildCount = () -> {
                String key = RedisKeyConstants.buildCountCommentKey(parentCommentId);
                if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                    redisTemplate.opsForHash().increment(key,
                            RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL, 1L);
                }
            };
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        incrementCachedChildCount.run();
                    }
                });
            } else {
                incrementCachedChildCount.run();
            }
        }

        CommentDTO publishCommentMqDTO = CommentDTO.builder()
                .noteId(comment.getNoteId())
                .contentId(comment.getContentUuid())
                .yearMonth(comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM")))
                .content(content)
                .imageUrl(comment.getImageUrl())
                .replyCommentId(comment.getReplyCommentId())
                .createTime(comment.getCreateTime())
                .creatorId(comment.getUserId())
                .build();
        SendMqRetryHelper sendMqRetryHelper = sendMqRetryHelperProvider.getIfAvailable();
        if (sendMqRetryHelper != null) {
            Runnable sendCommentEvent = () -> sendMqRetryHelper.send(MQConstants.TOPIC_PUBLISH_COMMENT,
                    MQConstants.TAG_PUBLISH_COMMENT, publishCommentMqDTO);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        sendCommentEvent.run();
                    }
                });
            } else {
                sendCommentEvent.run();
            }
        }
    }

    @Override
    public PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            FindChildCommentPageListReqVO request, String authorization) {
        long pageSize = 6L;
        long pageNo = request.pageNo();
        Long parentId = request.parentCommentId();
        Long total = readChildCommentTotal(parentId);
        if (total == null || total <= 0) {
            return PageResponse.success(List.of(), pageNo, 0, pageSize);
        }

        // 一级评论详情已经展示最早的一条回复，因此从后续回复继续分页。
        long offset = PageResponse.getOffset(pageNo, pageSize) + 1;
        List<TComment> comments = commentMapper.selectChildPageList(parentId, offset, pageSize);
        if (comments == null || comments.isEmpty()) {
            return PageResponse.success(List.of(), pageNo, total, pageSize);
        }

        List<FindCommentContentReqDTO> contentRequests = new ArrayList<>();
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        for (TComment comment : comments) {
            userIds.add(comment.getUserId());
            if (comment.getContentUuid() != null && !comment.getContentUuid().isBlank()) {
                contentRequests.add(new FindCommentContentReqDTO(comment.getNoteId(),
                        comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM")),
                        comment.getContentUuid()));
            }
            if (comment.getReplyCommentId() != null
                    && !Objects.equals(comment.getReplyCommentId(), comment.getParentId())
                    && comment.getReplyUserId() != null) {
                userIds.add(comment.getReplyUserId());
            }
        }

        Map<String, String> contentById = Map.of();
        if (!contentRequests.isEmpty()) {
            Response<List<FindCommentContentRspDTO>> response = keyValueFeignApi.batchFindCommentContent(contentRequests);
            if (response != null && response.isSuccess() && response.getData() != null) {
                contentById = response.getData().stream().filter(Objects::nonNull)
                        .collect(Collectors.toMap(FindCommentContentRspDTO::contentId,
                                FindCommentContentRspDTO::content, (first, ignored) -> first));
            }
        }

        Map<Long, FindUserByIdRspDTO> userById = Map.of();
        if (!userIds.isEmpty()) {
            Response<List<FindUserByIdRspDTO>> response = userFeignApi.findByIds(
                    authorization, new FindUsersByIdsReqDTO(List.copyOf(userIds)));
            if (response != null && response.isSuccess() && response.getData() != null) {
                userById = response.getData().stream().filter(Objects::nonNull)
                        .collect(Collectors.toMap(FindUserByIdRspDTO::id, Function.identity(), (first, ignored) -> first));
            }
        }

        List<FindChildCommentItemRspVO> items = new ArrayList<>(comments.size());
        for (TComment comment : comments) {
            FindUserByIdRspDTO author = userById.get(comment.getUserId());
            Long replyUserId = null;
            String replyUserName = null;
            if (comment.getReplyCommentId() != null
                    && !Objects.equals(comment.getReplyCommentId(), comment.getParentId())) {
                FindUserByIdRspDTO replyUser = userById.get(comment.getReplyUserId());
                if (replyUser != null) {
                    replyUserId = replyUser.id();
                    replyUserName = replyUser.nickName();
                }
            }
            String content = Boolean.TRUE.equals(comment.getIsContentEmpty())
                    ? null : contentById.get(comment.getContentUuid());
            items.add(new FindChildCommentItemRspVO(comment.getId(), comment.getUserId(),
                    author == null ? null : author.avatar(), author == null ? null : author.nickName(),
                    content, comment.getImageUrl(), formatRelativeTime(comment.getCreateTime()),
                    comment.getLikeTotal(), replyUserName, replyUserId));
        }
        return PageResponse.success(items, pageNo, total, pageSize);
    }

    private long readChildCommentTotal(Long parentId) {
        String key = RedisKeyConstants.buildCountCommentKey(parentId);
        Object cached = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL);
        if (cached != null) {
            return Long.parseLong(cached.toString());
        }

        Long total = commentMapper.selectChildCommentTotalById(parentId);
        if (total == null) {
            return 0L;
        }
        Boolean initialized = redisTemplate.opsForHash().putIfAbsent(
                key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL, Long.toString(total));
        if (Boolean.TRUE.equals(initialized)) {
            redisTemplate.expire(key, ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                    java.util.concurrent.TimeUnit.SECONDS);
        }
        // Concurrently published replies may have created or incremented the Hash during the DB read.
        Object current = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL);
        return current == null ? total : Long.parseLong(current.toString());
    }

    private static String formatRelativeTime(LocalDateTime createTime) {
        Duration age = Duration.between(createTime, LocalDateTime.now());
        if (age.isNegative() || age.toMinutes() < 1) return "刚刚";
        if (age.toHours() < 1) return age.toMinutes() + "分钟前";
        if (age.toDays() < 1) return age.toHours() + "小时前";
        if (age.toDays() < 30) return age.toDays() + "天前";
        return createTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}
