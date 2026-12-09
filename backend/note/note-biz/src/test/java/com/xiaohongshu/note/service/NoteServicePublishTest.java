package com.xiaohongshu.note.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;
import com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO;
import com.xiaohongshu.note.api.PublishNoteRequest;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.note.rpc.DistributedIdGeneratorRpcService;
import com.xiaohongshu.note.rpc.NoteContentRpcService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

class NoteServicePublishTest {
    private static final long OWNER_ID = 42L;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private KeyValueFeignApi kv;
    private NoteDOMapper notes;
    private DistributedIdGeneratorClient ids;
    private NoteService service;

    @BeforeEach
    void setUp() {
        kv = org.mockito.Mockito.mock(KeyValueFeignApi.class);
        notes = org.mockito.Mockito.mock(NoteDOMapper.class);
        ids = org.mockito.Mockito.mock(DistributedIdGeneratorClient.class);
        service = new com.xiaohongshu.note.service.impl.NoteServiceImpl(new NoteContentRpcService(kv), notes,
                new DistributedIdGeneratorRpcService(ids), objectMapper);

        when(ids.getSnowflakeId("xiaohongshu-note")).thenReturn("123456");
        when(kv.addNoteContent(any(AddNoteContentReqDTO.class))).thenAnswer(invocation -> {
            AddNoteContentReqDTO request = invocation.getArgument(0);
            return Response.success(new AddNoteContentRespDTO(UUID.fromString(request.getUuid())));
        });
        when(notes.insert(any(NoteDO.class))).thenReturn(1);
    }

    @Test
    void publishesImageNoteWithMetadataAndFullContentEnvelope() throws Exception {
        JsonNode image = objectMapper.readTree("\"https://cdn.example.com/image.jpg\"");
        PublishNoteRequest request = new PublishNoteRequest("标题", "正文", List.of(image), null,
                Map.of("https://cdn.example.com/image.jpg", "说明"), List.of("标签A", "标签B"), 7L, 1);

        NoteService.PublishedNote published = service.publish(OWNER_ID, request);

        assertEquals("标题", published.payload().title());
        assertEquals("正文", published.payload().content());
        assertEquals(7L, published.payload().categoryId());
        assertEquals(1, published.payload().type());
        assertEquals(2, published.payload().status());

        ArgumentCaptor<NoteDO> metadataCaptor = ArgumentCaptor.forClass(NoteDO.class);
        verify(notes).insert(metadataCaptor.capture());
        NoteDO metadata = metadataCaptor.getValue();
        assertEquals(123456L, metadata.getId());
        assertEquals(published.noteId().toString(), metadata.getContentUuid());
        assertEquals("标题", metadata.getTitle());
        assertEquals(OWNER_ID, metadata.getCreatorId());
        assertEquals(7L, metadata.getTopicId());
        assertEquals((byte) 0, metadata.getType());
        assertEquals((byte) 0, metadata.getStatus());
        assertEquals("https://cdn.example.com/image.jpg", metadata.getImgUris());

        ArgumentCaptor<AddNoteContentReqDTO> contentCaptor = ArgumentCaptor.forClass(AddNoteContentReqDTO.class);
        verify(kv).addNoteContent(contentCaptor.capture());
        JsonNode envelope = objectMapper.readTree(contentCaptor.getValue().getContent());
        assertEquals("正文", envelope.path("content").asText());
        assertEquals("标签A", envelope.path("tags").get(0).asText());
        assertEquals("说明", envelope.path("imageDescriptions").path("https://cdn.example.com/image.jpg").asText());
    }

    @Test
    void publishesVideoNoteAndMapsUploadedUrl() throws Exception {
        JsonNode video = objectMapper.readTree("{\"url\":\"https://cdn.example.com/video.mp4\",\"coverUrl\":\"https://cdn.example.com/cover.jpg\"}");
        PublishNoteRequest request = new PublishNoteRequest("视频标题", "视频正文", List.of(), video,
                Map.of(), List.of(), 9L, 2);

        service.publish(OWNER_ID, request);

        ArgumentCaptor<NoteDO> metadataCaptor = ArgumentCaptor.forClass(NoteDO.class);
        verify(notes).insert(metadataCaptor.capture());
        assertEquals((byte) 1, metadataCaptor.getValue().getType());
        assertEquals("https://cdn.example.com/video.mp4", metadataCaptor.getValue().getVideoUri());
    }

    @Test
    void rejectsInvalidTypeAndMissingMediaBeforeCallingDependencies() {
        PublishNoteRequest invalidType = new PublishNoteRequest("标题", "正文", List.of(), null,
                Map.of(), List.of(), 1L, 3);
        PublishNoteRequest noImages = new PublishNoteRequest("标题", "正文", List.of(), null,
                Map.of(), List.of(), 1L, 1);
        JsonNode videoWithoutUrl = objectMapper.createObjectNode().put("name", "clip.mp4");
        PublishNoteRequest noVideoUrl = new PublishNoteRequest("标题", "正文", List.of(), videoWithoutUrl,
                Map.of(), List.of(), 1L, 2);

        assertThrows(BizException.class, () -> service.publish(OWNER_ID, invalidType));
        assertThrows(BizException.class, () -> service.publish(OWNER_ID, noImages));
        assertThrows(BizException.class, () -> service.publish(OWNER_ID, noVideoUrl));

        verify(kv, never()).addNoteContent(any(AddNoteContentReqDTO.class));
        verify(ids, never()).getSnowflakeId("xiaohongshu-note");
    }

    @Test
    void removesCassandraContentWhenMetadataInsertFails() throws Exception {
        JsonNode image = objectMapper.readTree("\"https://cdn.example.com/image.jpg\"");
        PublishNoteRequest request = new PublishNoteRequest("标题", "正文", List.of(image), null,
                Map.of(), List.of(), 7L, 1);
        when(notes.insert(any(NoteDO.class))).thenThrow(new IllegalStateException("database unavailable"));
        when(kv.deleteNoteContent(any(DeleteNoteContentReqDTO.class))).thenReturn(Response.success());

        assertThrows(IllegalStateException.class, () -> service.publish(OWNER_ID, request));

        ArgumentCaptor<DeleteNoteContentReqDTO> rollback = ArgumentCaptor.forClass(DeleteNoteContentReqDTO.class);
        verify(kv).deleteNoteContent(rollback.capture());
        verify(kv).addNoteContent(any(AddNoteContentReqDTO.class));
        org.junit.jupiter.api.Assertions.assertNotNull(rollback.getValue().getUuid());
    }
}
