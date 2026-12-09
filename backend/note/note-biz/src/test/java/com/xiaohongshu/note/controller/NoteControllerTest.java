package com.xiaohongshu.note.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.service.NoteService;
import com.xiaohongshu.note.service.NoteService.Note;
import com.xiaohongshu.note.service.NoteService.PublishPayload;
import com.xiaohongshu.note.service.NoteService.PublishedNote;
import com.xiaohongshu.note.api.PublishNoteRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.mockito.ArgumentCaptor;

class NoteControllerTest {

    private static final long USER_ID = 42L;
    private static final UUID NOTE_ID = UUID.fromString("612e6272-c504-4e5a-a22d-88a6cc7ce13b");

    private NoteService notes;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        notes = org.mockito.Mockito.mock(NoteService.class);
        mvc = MockMvcBuilders.standaloneSetup(new NoteController(notes)).build();
    }

    @Test
    void createFindUpdateDeleteNoteOverHttp() throws Exception {
        when(notes.create(USER_ID, "初始正文")).thenReturn(new Note(NOTE_ID, "初始正文"));
        when(notes.find(USER_ID, NOTE_ID)).thenReturn(new Note(NOTE_ID, "初始正文"))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        when(notes.update(USER_ID, NOTE_ID, "修改后的正文"))
                .thenReturn(new Note(NOTE_ID, "修改后的正文"));

        mvc.perform(post("/notes")
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"初始正文\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.noteId").value(NOTE_ID.toString()))
                .andExpect(jsonPath("$.data.content").value("初始正文"));

        mvc.perform(get("/notes/{noteId}", NOTE_ID)
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("初始正文"));

        mvc.perform(patch("/notes/{noteId}", NOTE_ID)
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"修改后的正文\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("修改后的正文"));

        mvc.perform(delete("/notes/{noteId}", NOTE_ID)
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID))
                .andExpect(status().isNoContent());

        mvc.perform(get("/notes/{noteId}", NOTE_ID)
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsRequestsWithoutUserId() throws Exception {
        mvc.perform(post("/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"正文\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsBlankNoteContent() throws Exception {
        mvc.perform(post("/notes")
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publishesImageNoteAndAcceptsFrontendCategoryField() throws Exception {
        JsonNode image = new ObjectMapper().readTree("\"https://cdn.example.com/image.jpg\"");
        PublishPayload payload = new PublishPayload("测试标题", "正文内容", List.of(image), null,
                Map.of("https://cdn.example.com/image.jpg", "图片描述"), List.of("测试标签"), 7L, 1, 2);
        when(notes.publish(eq(USER_ID), any(PublishNoteRequest.class)))
                .thenReturn(new PublishedNote(NOTE_ID, payload));

        mvc.perform(post("/notes/publish")
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"测试标题","content":"正文内容","images":["https://cdn.example.com/image.jpg"],
                                 "imageDescriptions":{"https://cdn.example.com/image.jpg":"图片描述"},
                                 "tags":["测试标签"],"category_id":7,"type":1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.noteId").value(NOTE_ID.toString()))
                .andExpect(jsonPath("$.data.title").value("测试标题"))
                .andExpect(jsonPath("$.data.content").value("正文内容"))
                .andExpect(jsonPath("$.data.categoryId").value(7))
                .andExpect(jsonPath("$.data.images[0]").value("https://cdn.example.com/image.jpg"))
                .andExpect(jsonPath("$.data.tags[0]").value("测试标签"))
                .andExpect(jsonPath("$.data.status").value(2));

        ArgumentCaptor<PublishNoteRequest> request = ArgumentCaptor.forClass(PublishNoteRequest.class);
        verify(notes).publish(eq(USER_ID), request.capture());
        org.junit.jupiter.api.Assertions.assertEquals(7L, request.getValue().categoryId());
    }

    @Test
    void rejectsPublishWithoutUserIdOrRequiredFields() throws Exception {
        mvc.perform(post("/notes/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"标题\",\"content\":\"正文\",\"category_id\":7,\"type\":1}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/notes/publish")
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" \",\"content\":\"正文\",\"category_id\":7,\"type\":1}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/notes/publish")
                        .header(GlobalConstants.USER_ID_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"标题\",\"content\":\"正文\",\"type\":1}"))
                .andExpect(status().isBadRequest());
    }
}

