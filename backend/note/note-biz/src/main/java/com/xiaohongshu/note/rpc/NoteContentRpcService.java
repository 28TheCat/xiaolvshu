package com.xiaohongshu.note.rpc;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** 封装笔记服务对正文存储服务的远程调用及响应校验。 */
@Component
public class NoteContentRpcService {
    private final KeyValueFeignApi client;

    /** 创建正文存储 RPC 适配器。 */
    public NoteContentRpcService(KeyValueFeignApi client) {
        this.client = client;
    }

    /** 新增正文，并校验远程服务返回的正文 UUID。 */
    public void addNoteContent(UUID contentUuid, String content) {
        AddNoteContentReqDTO request = new AddNoteContentReqDTO();
        request.setUuid(contentUuid.toString());
        request.setContent(content);
        AddNoteContentRespDTO stored;
        try {
            stored = requireSuccess(client.addNoteContent(request));
        } catch (RuntimeException exception) {
            throw new BizException(CommonErrorCode.BUSINESS_ERROR, "笔记正文保存失败");
        }
        if (stored == null || !contentUuid.equals(stored.uuid())) {
            throw new BizException(CommonErrorCode.BUSINESS_ERROR, "笔记正文保存失败");
        }
    }

    /** 按 UUID 查询正文，并校验远程服务返回数据。 */
    public String findNoteContent(UUID contentUuid) {
        FindNoteContentReqDTO request = new FindNoteContentReqDTO();
        request.setUuid(contentUuid);
        FindNoteContentRspDTO stored = requireSuccess(client.findNoteContent(request));
        if (stored == null || !contentUuid.equals(stored.getUuid()) || stored.getContent() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "正文存储返回了无效数据");
        }
        return stored.getContent();
    }

    /** 更新指定 UUID 对应的正文。 */
    public void updateNoteContent(UUID contentUuid, String content) {
        requireSuccess(client.updateNoteContent(new UpdateNoteContentReqDTO(contentUuid, content)));
    }

    /** 删除指定 UUID 对应的正文。 */
    public void deleteNoteContent(UUID contentUuid) {
        DeleteNoteContentReqDTO request = new DeleteNoteContentReqDTO();
        request.setUuid(contentUuid);
        requireSuccess(client.deleteNoteContent(request));
    }

    /** 校验远程响应成功，并返回响应数据。 */
    private static <T> T requireSuccess(Response<T> response) {
        if (response == null || !response.isSuccess()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "笔记存储请求失败");
        }
        return response.getData();
    }
}
