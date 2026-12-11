package com.xiaohongshu.kv.service;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import java.util.List;

public interface NoteContentService {

    Response<AddNoteContentRespDTO> addNoteContent(AddNoteContentReqDTO addNoteContentReqDTO);

    Response<Void> batchAddCommentContent(List<AddCommentContentReqDTO> requests);

    Response<List<FindCommentContentRspDTO>> batchFindCommentContent(BatchFindCommentContentReqDTO request);

    Response<FindNoteContentRspDTO> findNoteContent(FindNoteContentReqDTO findNoteContentReqDTO);

    Response<Void> updateNoteContent(UpdateNoteContentReqDTO request);

    Response<Void> deleteNoteContent(DeleteNoteContentReqDTO deleteNoteContentReqDTO);

    Response<Void> deleteCommentContent(DeleteCommentContentReqDTO request);
}
