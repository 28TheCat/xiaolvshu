package com.xiaohongshu.kv.api;

import com.xiaohongshu.kv.constant.ApiConstants;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.Instant;
import java.util.List;

@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "keyValueFeignApi", url = "${kv.url:}")
public interface KeyValueFeignApi extends StoredNoteOperations {

    String PREFIX = "/kv";

    @GetMapping(PREFIX + "/{key}")
    KvEntryResponse get(@PathVariable("key") String key);

    @PutMapping(PREFIX + "/{key}")
    KvEntryResponse put(@PathVariable("key") String key, @RequestBody PutKvEntryRequest request);

    @DeleteMapping(PREFIX + "/{key}")
    void delete(@PathVariable("key") String key);

    @PostMapping(PREFIX + "/note/content/find")
    Response<FindNoteContentRspDTO> findNoteContent(@RequestBody FindNoteContentReqDTO request);

    @PostMapping(PREFIX + "/note/content/add")
    Response<AddNoteContentRespDTO> addNoteContent(@RequestBody AddNoteContentReqDTO request);

    @PostMapping(PREFIX + "/note/content/update")
    Response<Void> updateNoteContent(@RequestBody UpdateNoteContentReqDTO request);

    @PostMapping(PREFIX + "/comment/content/batchAdd")
    Response<Void> batchAddCommentContent(@RequestBody List<AddCommentContentReqDTO> requests);

    @PostMapping(PREFIX + "/note/content/delete")
    Response<Void> deleteNoteContent(@RequestBody DeleteNoteContentReqDTO request);

    record PutKvEntryRequest(String value) {
    }

    record KvEntryResponse(String key, String value, Instant updatedAt) {
    }
}
