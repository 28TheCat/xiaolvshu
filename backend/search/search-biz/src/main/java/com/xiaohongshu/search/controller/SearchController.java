package com.xiaohongshu.search.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.api.NoteSearchPage;
import com.xiaohongshu.search.api.UserSearchPage;
import com.xiaohongshu.search.service.SearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 搜索与索引维护 REST 控制器。
 *
 * <p>对外提供综合检索、用户检索、笔记检索以及索引文档的维护接口。
 */
@Validated
@RestController
@RequestMapping("/search")
public class SearchController {
    private final SearchService service;

    /**
     * 构造搜索控制器。
     *
     * @param service 搜索与索引业务服务
     */
    public SearchController(SearchService service) {
        this.service = service;
    }

    /**
     * 综合搜索接口。
     *
     * @param q    搜索关键词（可选）
     * @param type 文档类型过滤（可选）
     * @param tag  标签过滤（可选）
     * @param page 页码，默认值为 1，必须为正整数
     * @param size 每页大小，默认值为 20，必须为正整数
     * @return 包装 {@link SearchPage} 的统一成功响应
     */
    @GetMapping
    public Response<SearchPage> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "20") @Positive int size) {
        return Response.success(service.search(q, type, tag, page, size));
    }

    /**
     * 用户搜索接口。
     *
     * @param q    搜索关键词（必填且非空白）
     * @param page 页码，默认值为 1，必须为正整数
     * @param size 每页大小，默认值为 20，必须为正整数
     * @return 包装 {@link UserSearchPage} 的统一成功响应
     */
    @GetMapping("/users")
    public Response<UserSearchPage> searchUsers(
            @RequestParam @NotBlank String q,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "20") @Positive int size) {
        return Response.success(service.searchUsers(q, page, size));
    }

    /**
     * 笔记搜索接口。
     *
     * @param q    搜索关键词（可选）
     * @param page 页码，默认值为 1，必须为正整数
     * @param size 每页大小，默认值为 20，必须为正整数
     * @return 包装 {@link NoteSearchPage} 的统一成功响应
     */
    @GetMapping("/notes")
    public Response<NoteSearchPage> searchNotes(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "20") @Positive int size) {
        return Response.success(service.searchNotes(q, page, size));
    }

    /**
     * 新增或更新指定 ID 的搜索文档。
     *
     * @param id      文档唯一标识（非空白）
     * @param request 文档写入请求体
     * @return 统一成功响应
     */
    @PutMapping("/documents/{id}")
    public Response<Void> upsert(@PathVariable @NotBlank String id, @Valid @RequestBody SearchDocumentRequest request) {
        service.upsert(id, request);
        return Response.success();
    }

    /**
     * 删除指定 ID 的搜索文档。
     *
     * @param id 文档唯一标识（非空白）
     * @return 统一成功响应
     */
    @DeleteMapping("/documents/{id}")
    public Response<Void> delete(@PathVariable @NotBlank String id) {
        service.delete(id);
        return Response.success();
    }
}
