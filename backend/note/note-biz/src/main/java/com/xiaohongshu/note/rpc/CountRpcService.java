package com.xiaohongshu.note.rpc;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.count.api.CountFeignApi;
import com.xiaohongshu.count.model.dto.req.FindNoteCountsByIdsReqDTO;
import com.xiaohongshu.count.model.dto.rsp.FindNoteCountsByIdRspDTO;
import java.util.List;
import org.springframework.stereotype.Component;

/** 封装笔记服务对计数服务的批量调用。 */
@Component
public class CountRpcService {
    private final CountFeignApi client;

    public CountRpcService(CountFeignApi client) {
        this.client = client;
    }

    public List<FindNoteCountsByIdRspDTO> findByNoteIds(List<Long> noteIds) {
        if (noteIds == null || noteIds.isEmpty()) return List.of();
        Response<List<FindNoteCountsByIdRspDTO>> response =
                client.findNotesCount(new FindNoteCountsByIdsReqDTO(noteIds));
        return response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : List.of();
    }
}
