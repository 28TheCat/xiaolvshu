package com.xiaohongshu.kv.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 内部存储笔记正文操作契约。
 *
 * <p>定义基于 {@code ownerId} 与内容 {@code id} 的笔记正文创建、查询、更新与删除接口。
 */
public interface StoredNoteOperations {

    /** 内部笔记存储接口路径模板。 */
    String PATH = "/internal/kv/notes/{ownerId}/{id}";

    /**
     * 创建笔记正文记录。
     *
     * @param ownerId 笔记所属用户 ID
     * @param id      笔记内容 UUID
     * @param request 笔记正文内容
     * @return 已存储的笔记记录
     */
    @PostMapping(PATH)
    StoredNote create(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id,
            @Valid @RequestBody NoteContent request);

    /**
     * 查询指定笔记正文记录。
     *
     * @param ownerId 笔记所属用户 ID
     * @param id      笔记内容 UUID
     * @return 已存储的笔记记录
     */
    @GetMapping(PATH)
    StoredNote find(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id);

    /**
     * 更新指定笔记正文记录。
     *
     * @param ownerId 笔记所属用户 ID
     * @param id      笔记内容 UUID
     * @param request 新的笔记正文内容
     * @return 更新后的笔记记录
     */
    @PutMapping(PATH)
    StoredNote update(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id,
            @Valid @RequestBody NoteContent request);

    /**
     * 删除指定笔记正文记录。
     *
     * @param ownerId 笔记所属用户 ID
     * @param id      笔记内容 UUID
     */
    @DeleteMapping(PATH)
    void delete(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id);

    /**
     * 笔记正文请求体。
     *
     * @param content 笔记正文文本（非空白）
     */
    record NoteContent(@NotBlank(message = "笔记正文不能为空") String content) {}

    /**
     * 已存储的笔记正文视图。
     *
     * @param id      笔记内容 UUID
     * @param content 笔记正文文本
     */
    record StoredNote(UUID id, String content) {}
}
