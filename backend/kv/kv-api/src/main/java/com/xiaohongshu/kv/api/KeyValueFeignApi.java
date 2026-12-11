package com.xiaohongshu.kv.api;

import com.xiaohongshu.kv.constant.ApiConstants;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.req.BatchAddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.Instant;
import java.util.List;

/**
 * 键值存储（KV）服务 Feign 远程调用客户端。
 *
 * <p>提供通用 KV 键值对读写、笔记正文与评论内容的增删改查等内部 RPC 能力。
 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "keyValueFeignApi", url = "${kv.url:}")
public interface KeyValueFeignApi extends StoredNoteOperations {

    /** KV 服务接口的基础路径前缀。 */
    String PREFIX = "/kv";

    /**
     * 根据键名查询 KV 条目。
     *
     * @param key 键名
     * @return KV 条目响应（包含值与最后更新时间）
     */
    @GetMapping(PREFIX + "/{key}")
    KvEntryResponse get(@PathVariable("key") String key);

    /**
     * 写入或更新指定键名的 KV 条目。
     *
     * @param key     键名
     * @param request 写入请求体
     * @return 写入后的 KV 条目响应
     */
    @PutMapping(PREFIX + "/{key}")
    KvEntryResponse put(@PathVariable("key") String key, @RequestBody PutKvEntryRequest request);

    /**
     * 删除指定键名的 KV 条目。
     *
     * @param key 键名
     */
    @DeleteMapping(PREFIX + "/{key}")
    void delete(@PathVariable("key") String key);

    /**
     * 查询笔记正文内容。
     *
     * @param request 查询请求参数
     * @return 包含笔记正文的统一响应
     */
    @PostMapping(PREFIX + "/note/content/find")
    Response<FindNoteContentRspDTO> findNoteContent(@RequestBody FindNoteContentReqDTO request);

    /**
     * 新增笔记正文内容。
     *
     * @param request 新增请求参数
     * @return 包含生成内容标识的统一响应
     */
    @PostMapping(PREFIX + "/note/content/add")
    Response<AddNoteContentRespDTO> addNoteContent(@RequestBody AddNoteContentReqDTO request);

    /**
     * 更新笔记正文内容。
     *
     * @param request 更新请求参数
     * @return 统一成功响应
     */
    @PostMapping(PREFIX + "/note/content/update")
    Response<Void> updateNoteContent(@RequestBody UpdateNoteContentReqDTO request);

    /**
     * 批量新增评论正文内容。
     *
     * @param requests 评论内容新增请求列表
     * @return 统一成功响应
     */
    @PostMapping(PREFIX + "/comment/content/batchAdd")
    Response<Void> batchAddCommentContent(@RequestBody BatchAddCommentContentReqDTO request);

    @PostMapping(PREFIX + "/comment/content/batchFind")
    Response<List<FindCommentContentRspDTO>> batchFindCommentContent(@RequestBody BatchFindCommentContentReqDTO request);

    /** 删除评论正文内容。 */
    @PostMapping(PREFIX + "/comment/content/delete")
    Response<Void> deleteCommentContent(@RequestBody DeleteCommentContentReqDTO request);

    /**
     * 删除笔记正文内容。
     *
     * @param request 删除请求参数
     * @return 统一成功响应
     */
    @PostMapping(PREFIX + "/note/content/delete")
    Response<Void> deleteNoteContent(@RequestBody DeleteNoteContentReqDTO request);

    /**
     * 写入 KV 条目的请求体。
     *
     * @param value 待存储的字符串值
     */
    record PutKvEntryRequest(String value) {
    }

    /**
     * KV 条目查询与写入响应。
     *
     * @param key       键名
     * @param value     存储的值
     * @param updatedAt 最后更新时间
     */
    record KvEntryResponse(String key, String value, Instant updatedAt) {
    }
}
