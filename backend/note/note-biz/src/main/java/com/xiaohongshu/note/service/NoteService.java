package com.xiaohongshu.note.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaohongshu.note.api.PublishNoteRequest;
import com.xiaohongshu.note.api.NoteCursorPage;
import com.xiaohongshu.note.api.PagedItems;
import com.xiaohongshu.note.api.UserInteractionNoteView;
import com.xiaohongshu.note.api.NoteCardDTO;
import com.xiaohongshu.note.model.vo.FindPublishedNoteListReqVO;
import com.xiaohongshu.note.model.vo.UpdateNoteReqVO;
import com.xiaohongshu.note.model.vo.TopNoteReqVO;
import com.xiaohongshu.note.model.vo.UpdateNoteVisibleOnlyMeReqVO;
import com.xiaohongshu.note.model.vo.FindNoteDetailRspVO;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 定义笔记正文与元数据的业务操作契约。 */
public interface NoteService {
    /**
     * 创建仅包含正文的笔记，并建立正文与元数据的关联。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param content 笔记正文
     * @return 新建笔记及其正文
     */
    Note create(long ownerId, String content);

    /**
     * 发布包含分类和媒体信息的笔记。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param request 发布请求
     * @return 发布成功后的笔记信息
     */
    PublishedNote publish(long ownerId, PublishNoteRequest request);

    /**
     * 按主键游标查询当前用户的非删除笔记。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param cursor  上一页最后一条笔记的主键游标（首次查询可为 {@code null}）
     * @param size    单页最大返回条数
     * @return 游标分页结果
     */
    NoteCursorPage<NoteCardDTO> findMine(long ownerId, Long cursor, int size);

    /** 校验指定用户是否为笔记作者。 */
    boolean isOwner(long ownerId, long noteId);

    Long findAuthorId(long noteId);

    /** 查询指定作者已发布笔记及主页展示数据。 */
    NoteCursorPage<NoteCardDTO> findPublishedNotes(FindPublishedNoteListReqVO request, String authorization);

    PagedItems<UserInteractionNoteView> findUserInteractionNotes(long userId, boolean collections, int page, int limit);

    /**
     * 在单个事务中更新笔记元数据、失效详情缓存并同步正文存储。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param request 笔记更新请求参数
     */
    void updateNote(long ownerId, UpdateNoteReqVO request);

    /**
     * 更新指定笔记的置顶状态，并使笔记详情缓存失效。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param request 置顶状态变更请求参数
     */
    void topNote(long ownerId, TopNoteReqVO request);

    /**
     * 将指定笔记设置为仅所有者可见，并使共享及各实例本地缓存失效。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param request 可见性变更请求参数
     */
    void visibleOnlyMe(long ownerId, UpdateNoteVisibleOnlyMeReqVO request);

    /**
     * 删除指定用户拥有的笔记及其正文。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param noteId  笔记 ID
     */
    void deleteNote(long ownerId, long noteId);

    /**
     * 取消指定用户对指定笔记的点赞。
     *
     * @param userId 操作用户 ID
     * @param noteId 笔记 ID
     */
    InteractionResult unlikeNote(long userId, long noteId);

    /**
     * 为指定笔记添加当前用户的点赞。
     *
     * @param userId 操作用户 ID
     * @param noteId 笔记 ID
     */
    InteractionResult likeNote(long userId, long noteId);

    /** Ensure the current user has an active collection relation for the note. */
    InteractionResult collectNote(long userId, long noteId);

    /** Ensure the current user has no active collection relation for the note. */
    InteractionResult uncollectNote(long userId, long noteId);

    /**
     * 删除指定笔记的本地详情缓存。
     *
     * @param noteId 笔记 ID
     */
    void deleteNoteLocalCache(long noteId);

    /**
     * 查询笔记详情，并从用户服务补充发布者资料。
     *
     * @param noteId        笔记 ID
     * @param currentUserId 当前登录用户 ID（未登录时可为 {@code null}）
     * @param authorization 请求携带的认证令牌
     * @return 笔记详情响应视图
     */
    FindNoteDetailRspVO findDetail(long noteId, Long currentUserId, String authorization);

    /**
     * 查询指定用户拥有的笔记。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param contentUuid 正文存储标识
     * @return 笔记内容及发布元数据
     */
    Note find(long ownerId, UUID contentUuid);

    /**
     * 更新指定用户笔记的正文。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param contentUuid 正文存储标识
     * @param value 更新后的正文
     * @return 更新后的笔记
     */
    Note update(long ownerId, UUID contentUuid, String value);

    /**
     * 删除指定用户拥有的笔记及其正文。
     *
     * @param ownerId 笔记所有者用户 ID
     * @param contentUuid 正文存储标识
     */
    void delete(long ownerId, UUID contentUuid);

    /** 笔记查询结果；{@code payload} 在存在发布元数据时提供。 */
    record Note(UUID noteId, String content, PublishPayload payload) {
        /** 创建不含扩展发布信息的正文结果。 */
        public Note(UUID noteId, String content) {
            this(noteId, content, null);
        }
    }

    /** 笔记发布结果及其公开标识。 */
    record PublishedNote(UUID noteId, PublishPayload payload) {}

    /** Current interaction state and whether this request changed it. */
    record InteractionResult(boolean active, boolean changed) {}

    /** 笔记发布相关的标题、正文、媒体、分类及状态信息。 */
    record PublishPayload(String title, String content, List<JsonNode> images, JsonNode video,
            Map<String, String> imageDescriptions, List<String> tags, Long categoryId, Integer type, Integer status) {}
}
