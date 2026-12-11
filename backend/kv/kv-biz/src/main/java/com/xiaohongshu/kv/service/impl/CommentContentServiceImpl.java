package com.xiaohongshu.kv.service.impl;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.domain.dataobject.CommentContentDO;
import com.xiaohongshu.kv.domain.dataobject.CommentContentKey;
import com.xiaohongshu.kv.domain.repository.CommentContentRepository;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.kv.service.CommentContentService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** 评论内容业务实现。 */
@Service
public class CommentContentServiceImpl implements CommentContentService {
    private final CommentContentRepository repository;

    public CommentContentServiceImpl(CommentContentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Response<Void> batchAddCommentContent(List<AddCommentContentReqDTO> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("评论内容列表不能为空");
        }

        List<CommentContentDO> contents = requests.stream()
                .map(request -> new CommentContentDO(
                        new CommentContentKey(
                                request.noteId(), request.yearMonth(), UUID.fromString(request.contentId())),
                        request.content()))
                .toList();
        repository.saveAll(contents);
        return Response.success();
    }

    @Override
    public Response<List<FindCommentContentRspDTO>> batchFindCommentContent(BatchFindCommentContentReqDTO request) {
        if (request == null || request.commentContentKeys() == null || request.commentContentKeys().isEmpty()) {
            return Response.success(List.of());
        }

        List<FindCommentContentReqDTO> keys = request.commentContentKeys();
        Map<String, Set<UUID>> contentIdsByYearMonth = new LinkedHashMap<>();
        for (FindCommentContentReqDTO key : keys) {
            contentIdsByYearMonth
                    .computeIfAbsent(key.yearMonth(), ignored -> new LinkedHashSet<>())
                    .add(UUID.fromString(key.contentId()));
        }

        List<FindCommentContentRspDTO> contents = new ArrayList<>();
        contentIdsByYearMonth.forEach((yearMonth, contentIds) -> repository
                .findByKeyNoteIdAndKeyYearMonthAndKeyContentIdIn(
                        request.noteId(), yearMonth, List.copyOf(contentIds))
                .forEach(content -> contents.add(new FindCommentContentRspDTO(
                        content.getKey().getContentId().toString(), content.getContent()))));
        return Response.success(contents);
    }
}
