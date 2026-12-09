package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.enums.ResponseCodeEnum;
import com.xiaohongshu.note.exception.GlobalExceptionHandler;
import com.xiaohongshu.note.model.vo.FindNoteDetailRspVO;
import com.xiaohongshu.note.model.vo.UpdateNoteReqVO;
import com.xiaohongshu.note.service.NoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NoteDetailControllerTest {
    private static final long NOTE_ID = 101L;
    private static final long USER_ID = 42L;
    private static final String AUTHORIZATION = "Bearer test-token";

    private NoteService notes;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        notes = mock(NoteService.class);
        mvc = MockMvcBuilders.standaloneSetup(new NoteDetailController(notes))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsNoteDetailAndPassesCallerIdentityToService() throws Exception {
        var detail = new FindNoteDetailRspVO();
        detail.setId(NOTE_ID);
        detail.setTitle("测试笔记");
        detail.setContent("笔记正文");
        detail.setCreatorId(7L);
        detail.setCreatorName("发布者");
        when(notes.findDetail(NOTE_ID, USER_ID, AUTHORIZATION)).thenReturn(detail);

        mvc.perform(detailRequest("{\"id\":101}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(101))
                .andExpect(jsonPath("$.data.title").value("测试笔记"))
                .andExpect(jsonPath("$.data.content").value("笔记正文"))
                .andExpect(jsonPath("$.data.creatorId").value(7))
                .andExpect(jsonPath("$.data.creatorName").value("发布者"));
    }

    @Test
    void rejectsMissingNoteIdBeforeCallingService() throws Exception {
        mvc.perform(detailRequest("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("COMMON_400"))
                .andExpect(jsonPath("$.message").value("笔记 ID 不能为空"));
        verifyNoInteractions(notes);
    }

    @Test
    void returnsNotFoundForMissingNote() throws Exception {
        when(notes.findDetail(NOTE_ID, USER_ID, AUTHORIZATION))
                .thenThrow(new BizException(ResponseCodeEnum.NOTE_NOT_FOUND));

        mvc.perform(detailRequest("{\"id\":101}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOTE-20000"));
    }

    @Test
    void returnsForbiddenForPrivateNote() throws Exception {
        when(notes.findDetail(NOTE_ID, USER_ID, AUTHORIZATION))
                .thenThrow(new BizException(ResponseCodeEnum.NOTE_PRIVATE));

        mvc.perform(detailRequest("{\"id\":101}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("NOTE-20001"));
    }

    @Test
    void updatesNoteAndPassesCallerIdentityToService() throws Exception {
        mvc.perform(updateRequest("{\"id\":101,\"type\":0,\"imgUris\":[\"https://cdn.example.com/a.jpg\"],\"title\":\"新标题\",\"content\":\"新正文\",\"topicId\":9}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        org.mockito.ArgumentCaptor<UpdateNoteReqVO> request = org.mockito.ArgumentCaptor.forClass(UpdateNoteReqVO.class);
        verify(notes).updateNote(org.mockito.ArgumentMatchers.eq(USER_ID), request.capture());
        org.junit.jupiter.api.Assertions.assertEquals(NOTE_ID, request.getValue().getId());
        org.junit.jupiter.api.Assertions.assertEquals("新标题", request.getValue().getTitle());
        org.junit.jupiter.api.Assertions.assertEquals("新正文", request.getValue().getContent());
        org.junit.jupiter.api.Assertions.assertEquals(9L, request.getValue().getTopicId());
    }

    @Test
    void rejectsUpdateWithoutAuthenticatedUser() throws Exception {
        mvc.perform(post("/note/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":101,\"type\":0,\"imgUris\":[\"https://cdn.example.com/a.jpg\"],\"title\":\"标题\",\"content\":\"正文\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(notes);
    }

    @Test
    void rejectsInvalidUpdateRequestBeforeCallingService() throws Exception {
        mvc.perform(updateRequest("{\"id\":101,\"type\":0,\"imgUris\":[\"https://cdn.example.com/a.jpg\"],\"title\":\"\",\"content\":\"正文\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(notes);
    }

    @Test
    void mapsNoteUpdateFailureToBusinessError() throws Exception {
        org.mockito.Mockito.doThrow(new BizException(ResponseCodeEnum.NOTE_UPDATE_FAILED))
                .when(notes).updateNote(org.mockito.ArgumentMatchers.eq(USER_ID), org.mockito.ArgumentMatchers.any());

        mvc.perform(updateRequest("{\"id\":101,\"type\":0,\"imgUris\":[\"https://cdn.example.com/a.jpg\"],\"title\":\"标题\",\"content\":\"正文\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("NOTE-20006"));
    }

    private MockHttpServletRequestBuilder detailRequest(String body) {
        return post("/note/detail")
                .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION)
                .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private MockHttpServletRequestBuilder updateRequest(String body) {
        return post("/note/update")
                .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
