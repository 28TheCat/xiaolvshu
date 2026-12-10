package com.xiaohongshu.kv.service;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Service;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.kv.domain.dataobject.NoteContentDO;
import com.xiaohongshu.kv.domain.dataobject.CommentContentDO;
import com.xiaohongshu.kv.domain.dataobject.CommentContentKey;
import com.xiaohongshu.kv.domain.repository.NoteContentRepository;
import com.xiaohongshu.kv.domain.repository.CommentContentRepository;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.kv.enums.ResponseCodeEnum;

@Service
public class NoteContentServiceImpl implements NoteContentService {

    private final NoteContentRepository repository;
    private final CqlSession cqlSession;
    private final CommentContentRepository commentContentRepository;

    public NoteContentServiceImpl(NoteContentRepository repository, CqlSession cqlSession,
            CommentContentRepository commentContentRepository) {
        this.repository = repository;
        this.cqlSession = cqlSession;
        this.commentContentRepository = commentContentRepository;
    }

    @Override
    public Response<AddNoteContentRespDTO> addNoteContent(AddNoteContentReqDTO request) {
        UUID id = UUID.fromString(request.getUuid());
        NoteContentDO noteContent = new NoteContentDO(id, request.getContent());
        repository.save(noteContent);
        return Response.success(new AddNoteContentRespDTO(id));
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
        commentContentRepository.saveAll(contents);
        return Response.success(null);
    }

    @Override
    public Response<List<FindCommentContentRspDTO>> batchFindCommentContent(List<FindCommentContentReqDTO> requests) {
        if (requests == null || requests.isEmpty()) {
            return Response.success(List.of());
        }
        List<FindCommentContentRspDTO> contents = requests.stream()
                .map(request -> commentContentRepository.findById(new CommentContentKey(
                                request.noteId(), request.yearMonth(), UUID.fromString(request.contentId())))
                        .map(content -> new FindCommentContentRspDTO(request.contentId(), content.getContent()))
                        .orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
        return Response.success(contents);
    }

    @Override
    public Response<FindNoteContentRspDTO> findNoteContent(FindNoteContentReqDTO request) {
        NoteContentDO noteContent = repository.findById(request.getUuid())
                .orElseThrow(() -> new BizException(ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND));

        FindNoteContentRspDTO response = new FindNoteContentRspDTO();
        response.setUuid(noteContent.getId());
        response.setContent(noteContent.getContent());
        return Response.success(response);
    }

    @Override
    public Response<Void> updateNoteContent(UpdateNoteContentReqDTO request) {
        SimpleStatement update = SimpleStatement.newInstance(
                "UPDATE note_content SET content = ? WHERE id = ? IF EXISTS",
                request.content(), request.uuid());
        if (!cqlSession.execute(update).wasApplied()) {
            throw new BizException(ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND);
        }
        return Response.success(null);
    }

    @Override
    public Response<Void> deleteNoteContent(DeleteNoteContentReqDTO request) {
        UUID uuid = request.getUuid();
        if (!repository.existsById(uuid)) {
            throw new BizException(ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND);
        }
        repository.deleteById(uuid);
        return Response.success(null);
    }
}
