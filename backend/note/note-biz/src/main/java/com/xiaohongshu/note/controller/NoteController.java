package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.api.FindMyNotesRequest;
import com.xiaohongshu.note.api.NoteRequest;
import com.xiaohongshu.note.api.NoteCardDTO;
import com.xiaohongshu.note.api.NoteCursorPage;
import com.xiaohongshu.note.api.NoteView;
import com.xiaohongshu.note.api.PublishNoteRequest;
import com.xiaohongshu.note.api.PublishedNoteView;
import com.xiaohongshu.note.model.vo.PublishNoteReqVO;
import com.xiaohongshu.note.model.vo.FindPublishedNoteListReqVO;
import com.xiaohongshu.note.service.NoteService;
import com.xiaohongshu.note.service.NoteService.Note;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

/** 提供笔记创建、发布、查询、更新和删除接口。 */
@RestController
@RequestMapping("/notes")
@Validated
public class NoteController {
    private final NoteService notes;

    /** 创建控制器并注入笔记业务服务。 */
    public NoteController(NoteService notes) {
        this.notes = notes;
    }

    /**
     * 查询当前登录用户的笔记列表，按 ID 倒序游标分页。
     *
     * @param userId  请求头透传的当前用户 ID
     * @param request 分页查询请求体（可选）
     * @return 笔记卡片游标分页结果
     */
    @PostMapping("/mine")
    public Response<NoteCursorPage<NoteCardDTO>> findMine(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @RequestBody(required = false) @Valid FindMyNotesRequest request) {
        Long cursor = request == null ? null : request.cursor();
        int size = request == null ? 20 : request.resolveSize();
        return Response.success(notes.findMine(requireUser(userId), cursor, size));
    }

    /** 查询个人主页中指定作者已发布的笔记列表。 */
    @PostMapping("/published")
    public Response<NoteCursorPage<NoteCardDTO>> findPublishedNotes(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody FindPublishedNoteListReqVO request) {
        return Response.success(notes.findPublishedNotes(request, authorization));
    }

    /**
     * 创建仅包含正文的笔记，并返回新建资源地址（201 Created）。
     *
     * @param userId  请求头透传的当前用户 ID
     * @param request 笔记创建请求体
     * @return 包含新建笔记视图的 HTTP 201 响应
     */
    @PostMapping
    public ResponseEntity<Response<NoteView>> create(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @Valid @RequestBody NoteRequest request) {
        Note note = notes.create(requireUser(userId), request.content());
        return ResponseEntity.created(URI.create("/api/notes/" + note.noteId()))
                .body(Response.success(new NoteView(note.noteId(), note.content())));
    }

    /**
     * 发布包含媒体及分类信息的笔记。
     *
     * @param userId  请求头透传的当前用户 ID
     * @param request 笔记发布请求体
     * @return 包含已发布笔记视图的 HTTP 201 响应
     */
    @PostMapping("/publish")
    public ResponseEntity<Response<PublishedNoteView>> publish(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @Valid @RequestBody PublishNoteReqVO request) {
        NoteService.PublishedNote note = notes.publish(requireUser(userId), toApiRequest(request));
        NoteService.PublishPayload payload = note.payload();
        PublishedNoteView view = new PublishedNoteView(note.noteId(), payload.title(), payload.content(),
                payload.images(), payload.video(), payload.imageDescriptions(), payload.tags(),
                payload.categoryId(), payload.type(), payload.status());
        return ResponseEntity.created(URI.create("/api/notes/" + note.noteId()))
                .body(Response.success(view));
    }

    /** 将 HTTP 请求对象转换为服务层契约对象。 */
    private static PublishNoteRequest toApiRequest(PublishNoteReqVO request) {
        return new PublishNoteRequest(request.getTitle(), request.getContent(), request.getImages(),
                request.getVideo(), request.getImageDescriptions(), request.getTags(), request.getCategoryId(),
                request.getType(), request.getMentionUserIds());
    }

    /** 查询当前用户拥有的笔记。 */
    @GetMapping("/{noteId}")
    public Response<NoteView> find(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable UUID noteId) {
        return Response.success(toView(notes.find(requireUser(userId), noteId)));
    }

    /** 校验当前用户是否为指定笔记作者，供内部业务权限检查使用。 */
    @GetMapping("/{noteId}/owner")
    public Response<Boolean> isOwner(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable long noteId) {
        return Response.success(notes.isOwner(requireUser(userId), noteId));
    }

    /** Internal event enrichment endpoint; the identity header is required by the service gateway contract. */
    @GetMapping("/{noteId}/author-id")
    public Response<Long> findAuthorId(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable long noteId) {
        requireUser(userId);
        return Response.success(notes.findAuthorId(noteId));
    }

    /** 更新当前用户笔记的正文。 */
    @PatchMapping("/{noteId}")
    public Response<NoteView> update(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable UUID noteId, @Valid @RequestBody NoteRequest request) {
        return Response.success(toView(notes.update(requireUser(userId), noteId, request.content())));
    }

    /** 删除当前用户拥有的笔记。 */
    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> delete(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable UUID noteId) {
        notes.delete(requireUser(userId), noteId);
        return ResponseEntity.noContent().build();
    }

    /** 校验网关注入的用户标识。 */
    private static long requireUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }

    /** 将服务层结果转换为 REST 响应模型。 */
    private static NoteView toView(Note note) {
        NoteService.PublishPayload payload = note.payload();
        if (payload == null) {
            return new NoteView(note.noteId(), note.content());
        }
        return new NoteView(note.noteId(), note.content(), payload.title(), payload.images(), payload.video(),
                payload.imageDescriptions(), payload.tags(), payload.categoryId(), payload.type(), payload.status());
    }
}
