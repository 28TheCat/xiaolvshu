package com.xiaohongshu.search.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.NoteSearchRequest;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchRequest;
import com.xiaohongshu.search.api.UserSearchRequest;
import com.xiaohongshu.search.model.vo.SearchNoteRspVO;
import com.xiaohongshu.search.model.vo.SearchRspVO;
import com.xiaohongshu.search.model.vo.SearchUserRspVO;
import com.xiaohongshu.search.service.SearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
     * @param request 综合搜索请求体（可选）
     * @return 包装 {@link SearchRspVO} 的统一成功响应
     */
    @PostMapping
    public Response<SearchRspVO> search(@RequestBody(required = false) @Valid SearchRequest request) {
        String q = request == null ? null : request.q();
        String type = request == null ? null : request.type();
        String tag = request == null ? null : request.tag();
        int page = request == null ? 1 : request.resolvePage();
        int size = request == null ? 20 : request.resolveSize();
        return Response.success(SearchRspVO.from(service.search(q, type, tag, page, size)));
    }

    /**
     * 用户搜索接口。
     *
     * @param request 用户搜索请求体
     * @return 包装 {@link SearchUserRspVO} 的统一成功响应
     */
    @PostMapping("/users")
    public Response<SearchUserRspVO> searchUsers(@Valid @RequestBody UserSearchRequest request) {
        return Response.success(SearchUserRspVO.from(
                service.searchUsers(request.q(), request.resolvePage(), request.resolveSize())));
    }

    /**
     * 笔记搜索接口。
     *
     * @param request 笔记搜索请求体（可选）
     * @return 包装 {@link SearchNoteRspVO} 的统一成功响应
     */
    @PostMapping("/notes")
    public Response<SearchNoteRspVO> searchNotes(@RequestBody(required = false) @Valid NoteSearchRequest request) {
        String q = request == null ? null : request.q();
        int page = request == null ? 1 : request.resolvePage();
        int size = request == null ? 20 : request.resolveSize();
        return Response.success(SearchNoteRspVO.from(service.searchNotes(q, page, size)));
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
