package com.xiaohongshu.kv.rpc;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.kv.service.NoteContentService;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** 封装 KV 笔记内容查询调用。 */
@Component
public class KeyValueRpcService {
    private final NoteContentService noteContentService;

    public KeyValueRpcService(NoteContentService noteContentService) {
        this.noteContentService = noteContentService;
    }

    /** 按内容 UUID 查询笔记内容。 */
    public String findNoteContent(UUID contentUuid) {
        FindNoteContentReqDTO request = new FindNoteContentReqDTO();
        request.setUuid(contentUuid);
        Response<FindNoteContentRspDTO> response = noteContentService.findNoteContent(request);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException("笔记内容查询失败");
        }
        FindNoteContentRspDTO content = response.getData();
        if (!contentUuid.equals(content.getUuid()) || content.getContent() == null) {
            throw new IllegalStateException("笔记内容查询返回无效数据");
        }
        return content.getContent();
    }
}
