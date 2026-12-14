package com.xiaohongshu.note.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.mapper.TopicDOMapper;
import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.note.model.vo.UpdateNoteReqVO;
import com.xiaohongshu.note.rpc.DistributedIdGeneratorRpcService;
import com.xiaohongshu.note.rpc.NoteContentRpcService;
import com.xiaohongshu.note.service.impl.NoteServiceImpl;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class NoteServiceUpdateTest {
    private static final long NOTE_ID = 101L;
    private static final long OWNER_ID = 42L;
    private static final UUID CONTENT_UUID = UUID.fromString("12345678-1234-1234-1234-123456789abc");

    private KeyValueFeignApi kv;
    private NoteDOMapper notes;
    private TopicDOMapper topics;
    private NoteDetailCache cache;
    private NoteServiceImpl service;

    @BeforeEach
    void setUp() {
        kv = org.mockito.Mockito.mock(KeyValueFeignApi.class);
        notes = org.mockito.Mockito.mock(NoteDOMapper.class);
        topics = org.mockito.Mockito.mock(TopicDOMapper.class);
        DistributedIdGeneratorClient ids = org.mockito.Mockito.mock(DistributedIdGeneratorClient.class);
        cache = org.mockito.Mockito.mock(NoteDetailCache.class);
        service = new NoteServiceImpl(new NoteContentRpcService(kv), notes,
                new DistributedIdGeneratorRpcService(ids), new ObjectMapper(), topics);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "detailCache", cache);
        NoteDO metadata = new NoteDO();
        metadata.setId(NOTE_ID);
        metadata.setCreatorId(OWNER_ID);
        metadata.setContentUuid(CONTENT_UUID.toString());
        metadata.setTopicId(3L);
        metadata.setTopicName("旧话题");
        when(notes.lockById(NOTE_ID)).thenReturn(metadata);
        when(notes.updateByPrimaryKeySelective(any(NoteDO.class))).thenReturn(1);
        when(topics.selectNameByPrimaryKey(9L)).thenReturn("新话题");
        when(notes.claimVersion(any())).thenReturn(1);
        when(kv.addNoteContent(any())).thenAnswer(invocation -> {
            com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO request = invocation.getArgument(0);
            return Response.success(new com.xiaohongshu.kv.dto.resp.AddNoteContentRespDTO(UUID.fromString(request.getUuid())));
        });
    }

    @Test
    void updatesImageNoteMetadataAndStoredContent() throws Exception {
        UpdateNoteReqVO request = request(0, "新标题", "新正文");
        request.setImgUris(java.util.List.of("https://cdn.example.com/a.jpg", "https://cdn.example.com/b.jpg"));
        request.setTopicId(9L);

        service.updateNote(OWNER_ID, request);

        ArgumentCaptor<NoteDO> metadata = ArgumentCaptor.forClass(NoteDO.class);
        verify(notes).updateByPrimaryKeySelective(metadata.capture());
        assertEquals("新标题", metadata.getValue().getTitle());
        assertEquals("新话题", metadata.getValue().getTopicName());
        assertEquals("https://cdn.example.com/a.jpg,https://cdn.example.com/b.jpg", metadata.getValue().getImgUris());
        assertEquals((byte) 0, metadata.getValue().getType());
        verify(cache).evict(NOTE_ID);

        ArgumentCaptor<AddNoteContentReqDTO> content = ArgumentCaptor.forClass(AddNoteContentReqDTO.class);
        verify(kv).addNoteContent(content.capture());
        assertEquals(CONTENT_UUID.toString(), metadata.getValue().getContentUuid());
        assertEquals(metadata.getValue().getContentVersionUuid(), content.getValue().getUuid());
        org.junit.jupiter.api.Assertions.assertNotEquals(CONTENT_UUID.toString(), content.getValue().getUuid());
        verify(notes).retireVersion(CONTENT_UUID.toString());
        verify(notes).reserveVersion(content.getValue().getUuid());
        org.junit.jupiter.api.Assertions.assertEquals("新正文", new ObjectMapper().readTree(content.getValue().getContent()).path("content").asText());
    }

    @Test
    void addsContentWhenLegacyNoteHasNoContentUuid() {
        NoteDO metadata = new NoteDO();
        metadata.setId(NOTE_ID);
        metadata.setCreatorId(OWNER_ID);
        when(notes.lockById(NOTE_ID)).thenReturn(metadata);
        service.updateNote(OWNER_ID, request(1, "视频标题", "视频正文"));

        ArgumentCaptor<com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO> added =
                ArgumentCaptor.forClass(com.xiaohongshu.kv.dto.req.AddNoteContentReqDTO.class);
        verify(kv).addNoteContent(added.capture());
        verify(kv, never()).updateNoteContent(any());
        assertEquals(added.getValue().getUuid(), metadata.getContentUuid());
    }

    @Test
    void rejectsNonOwnerInvalidTypeAndMissingImageWithoutWrites() {
        assertThrows(BizException.class, () -> service.updateNote(99L, request(0, "标题", "正文")));
        assertThrows(BizException.class, () -> service.updateNote(OWNER_ID, request(7, "标题", "正文")));
        UpdateNoteReqVO missingImages = request(0, "标题", "正文");
        missingImages.setImgUris(java.util.List.of());
        assertThrows(BizException.class, () -> service.updateNote(OWNER_ID, missingImages));
        verify(notes, never()).updateByPrimaryKeySelective(any());
        verify(kv, never()).updateNoteContent(any());
    }

    @Test
    void mapsContentStorageFailureToUpdateError() {
        org.mockito.Mockito.doThrow(new RuntimeException("KV unavailable")).when(kv).addNoteContent(any());

        BizException error = assertThrows(BizException.class,
                () -> service.updateNote(OWNER_ID, request(1, "标题", "正文")));

        assertEquals("NOTE-20006", error.getErrorCode());
    }

    private static UpdateNoteReqVO request(int type, String title, String content) {
        UpdateNoteReqVO request = new UpdateNoteReqVO();
        request.setId(NOTE_ID);
        request.setType(type);
        request.setTitle(title);
        request.setContent(content);
        if (type == 0) request.setImgUris(java.util.List.of("https://cdn.example.com/a.jpg"));
        if (type == 1) request.setVideoUri("https://cdn.example.com/video.mp4");
        return request;
    }
}
