package com.xiaohongshu.kv.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.datastax.oss.driver.api.core.CqlSession;
import org.springframework.data.cassandra.core.CassandraTemplate;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.kv.domain.repository.CommentContentRepository;
import com.xiaohongshu.kv.domain.repository.NoteContentRepository;
import com.xiaohongshu.kv.dto.req.DeleteNoteContentReqDTO;

class NoteContentServiceImplTest {

    @Test
    void deleteNoteContentRemovesRecordByPrimaryKey() {
        UUID primaryKey = UUID.randomUUID();
        Set<UUID> storedIds = new HashSet<>(Set.of(primaryKey));
        NoteContentRepository repository = mock(NoteContentRepository.class);
        when(repository.existsById(primaryKey)).thenAnswer(call -> storedIds.contains(call.getArgument(0)));
        doAnswer(call -> {
            storedIds.remove(call.getArgument(0));
            return null;
        }).when(repository).deleteById(primaryKey);

        NoteContentServiceImpl service = new NoteContentServiceImpl(
                repository, mock(CqlSession.class), mock(CommentContentRepository.class), mock(CassandraTemplate.class));
        DeleteNoteContentReqDTO request = new DeleteNoteContentReqDTO();
        request.setUuid(primaryKey);

        assertNotNull(service.deleteNoteContent(request));
        assertFalse(storedIds.contains(primaryKey), "删除后主键对应的记录应不存在");
    }

    @Test
    void deleteNoteContentReportsMissingPrimaryKey() {
        UUID primaryKey = UUID.randomUUID();
        NoteContentRepository repository = mock(NoteContentRepository.class);
        when(repository.existsById(primaryKey)).thenReturn(false);

        NoteContentServiceImpl service = new NoteContentServiceImpl(
                repository, mock(CqlSession.class), mock(CommentContentRepository.class), mock(CassandraTemplate.class));
        DeleteNoteContentReqDTO request = new DeleteNoteContentReqDTO();
        request.setUuid(primaryKey);

        assertThrows(BizException.class, () -> service.deleteNoteContent(request));
    }
}
