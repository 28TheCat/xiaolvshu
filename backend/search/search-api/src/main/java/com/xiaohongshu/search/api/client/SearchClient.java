package com.xiaohongshu.search.api.client;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.api.NoteSearchPage;
import com.xiaohongshu.search.api.UserSearchPage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 搜索服务 Feign 远程调用客户端。
 *
 * <p>供微服务内部其他模块调用，提供综合检索、用户/笔记检索及索引文档维护能力。
 */
@FeignClient(name = "search", path = "/search")
public interface SearchClient {

    /**
     * 综合检索文档。
     *
     * @param q    搜索关键词（可选）
     * @param type 文档类型过滤（可选）
     * @param tag  标签过滤（可选）
     * @param page 页码，默认值为 1
     * @param size 每页条数，默认值为 20
     * @return 综合搜索分页响应
     */
    @GetMapping
    Response<SearchPage> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size);

    /**
     * 检索用户文档。
     *
     * @param q    搜索关键词
     * @param page 页码，默认值为 1
     * @param size 每页条数，默认值为 20
     * @return 用户搜索分页响应
     */
    @GetMapping("/users")
    Response<UserSearchPage> searchUsers(@RequestParam String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size);

    /**
     * 检索笔记文档。
     *
     * @param q    搜索关键词（可选）
     * @param page 页码，默认值为 1
     * @param size 每页条数，默认值为 20
     * @return 笔记搜索分页响应
     */
    @GetMapping("/notes")
    Response<NoteSearchPage> searchNotes(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size);

    /**
     * 新增或更新指定 ID 的搜索文档。
     *
     * @param id       文档唯一标识
     * @param document 文档内容请求体
     * @return 统一成功响应
     */
    @PutMapping("/documents/{id}")
    Response<Void> upsert(@PathVariable String id, @RequestBody SearchDocumentRequest document);

    /**
     * 删除指定 ID 的搜索文档。
     *
     * @param id 文档唯一标识
     * @return 统一成功响应
     */
    @DeleteMapping("/documents/{id}")
    Response<Void> delete(@PathVariable String id);
}
