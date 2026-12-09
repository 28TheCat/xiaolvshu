package com.xiaohongshu.kv.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.UpdateNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.kv.service.NoteContentService;

@RestController
@RequestMapping("/kv/note/content")
public class NoteContentController {

    private final NoteContentService noteContentService;

    public NoteContentController(NoteContentService noteContentService) {
        this.noteContentService = noteContentService;
    }

    @PostMapping("/add")
    public Response<AddNoteContentRespDTO> addNoteContent(@Valid @RequestBody AddNoteContentReqDTO request) {
        return noteContentService.addNoteContent(request);
    }

    @PostMapping("/find")
    public Response<FindNoteContentRspDTO> findNoteContent(@Valid @RequestBody FindNoteContentReqDTO request) {
        return noteContentService.findNoteContent(request);
    }

    @PostMapping("/update")
    public Response<Void> updateNoteContent(@Valid @RequestBody UpdateNoteContentReqDTO request) {
        return noteContentService.updateNoteContent(request);
    }

    @PostMapping("/delete")
    public Response<Void> deleteNoteContent(@Valid @RequestBody DeleteNoteContentReqDTO request) {
        return noteContentService.deleteNoteContent(request);
    }
}
