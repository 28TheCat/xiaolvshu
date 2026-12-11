package com.xiaohongshu.count.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.count.model.dto.req.FindNoteCountsByIdsReqDTO;
import com.xiaohongshu.count.model.dto.rsp.FindNoteCountsByIdRspDTO;
import com.xiaohongshu.count.service.NoteCountQueryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 笔记计数查询 REST 控制器。
 *
 * <p>对外及内部微服务提供批量查询笔记点赞、收藏、评论等计数的 HTTP 接口。
 */
@RestController
public class NoteCountController {
    private final NoteCountQueryService counts;

    /**
     * 构造笔记计数控制器。
     *
     * @param counts 笔记计数查询服务
     */
    public NoteCountController(NoteCountQueryService counts) {
        this.counts = counts;
    }

    /**
     * 批量查询笔记计数数据。
     *
     * @param request 包含笔记 ID 集合的查询请求体
     * @return 包装笔记计数列表的统一成功响应
     */
    @PostMapping("/count/notes/data")
    public Response<List<FindNoteCountsByIdRspDTO>> findNotesCount(
            @Valid @RequestBody FindNoteCountsByIdsReqDTO request) {
        return Response.success(counts.findByNoteIds(request.noteIds()));
    }
}
