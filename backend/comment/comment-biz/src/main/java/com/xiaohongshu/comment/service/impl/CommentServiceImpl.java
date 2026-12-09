package com.xiaohongshu.comment.service.impl;

import com.xiaohongshu.comment.enums.ResponseCodeEnum;
import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.UserContext;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 评论业务实现。 */
@Service
public class CommentServiceImpl implements CommentService {

    private final TCommentMapper commentMapper;
    private final ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider;

    public CommentServiceImpl(TCommentMapper commentMapper,
                              ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider) {
        this.commentMapper = commentMapper;
        this.sendMqRetryHelperProvider = sendMqRetryHelperProvider;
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

        CommentDTO publishCommentMqDTO = CommentDTO.builder()
                .noteId(comment.getNoteId())
                .content(content)
                .imageUrl(comment.getImageUrl())
                .replyCommentId(comment.getReplyCommentId())
                .createTime(comment.getCreateTime())
                .creatorId(comment.getUserId())
                .build();
        SendMqRetryHelper sendMqRetryHelper = sendMqRetryHelperProvider.getIfAvailable();
        if (sendMqRetryHelper != null) {
            sendMqRetryHelper.send(MQConstants.TOPIC_PUBLISH_COMMENT,
                    MQConstants.TAG_PUBLISH_COMMENT, publishCommentMqDTO);
        }
    }
}
