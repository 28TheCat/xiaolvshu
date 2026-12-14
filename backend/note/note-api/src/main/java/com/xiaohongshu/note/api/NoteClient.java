package com.xiaohongshu.note.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.constant.ApiConstants;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/** 笔记服务的跨服务调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "noteClient", url = "${note.url:}")
public interface NoteClient {
    /** 笔记服务 REST API 的基础路径。 */
    String PREFIX = "/notes";

    /** 创建仅包含正文的笔记。 */
    @PostMapping(PREFIX)
    Response<NoteView> create(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @RequestBody NoteRequest request);

    /** 发布带分类及媒体信息的笔记。 */
    @PostMapping(PREFIX + "/publish")
    Response<PublishedNoteView> publish(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @RequestBody PublishNoteRequest request);

    /** 按游标查询当前用户拥有的笔记卡片列表。 */
    @PostMapping(PREFIX + "/mine")
    Response<NoteCursorPage<NoteCardDTO>> findMine(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @RequestBody FindMyNotesRequest request);

    /** 更新笔记正文、媒体和话题信息。 */
    @PostMapping("/note/update")
    Response<Void> updateNote(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @RequestBody UpdateNoteRequest request);

    /** 按内容 UUID 查询当前用户拥有的笔记。 */
    @GetMapping(PREFIX + "/{noteId}")
    Response<NoteView> find(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @PathVariable("noteId") UUID noteId);

    /** 查询指定用户是否为某个笔记的作者。 */
    @GetMapping(PREFIX + "/{noteId}/owner")
    Response<Boolean> isOwner(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @PathVariable("noteId") long noteId);

    /** Returns the immutable author id for a note, for internal event enrichment. */
    @GetMapping(PREFIX + "/{noteId}/author-id")
    Response<Long> findAuthorId(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @PathVariable("noteId") long noteId);

    /** 更新当前用户拥有的笔记正文。 */
    @PatchMapping(PREFIX + "/{noteId}")
    Response<NoteView> update(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @PathVariable("noteId") UUID noteId, @RequestBody NoteRequest request);

    /** 删除当前用户拥有的笔记及其正文。 */
    @DeleteMapping(PREFIX + "/{noteId}")
    void delete(@RequestHeader(GlobalConstants.USER_ID_HEADER) long userId,
            @PathVariable("noteId") UUID noteId);
}
