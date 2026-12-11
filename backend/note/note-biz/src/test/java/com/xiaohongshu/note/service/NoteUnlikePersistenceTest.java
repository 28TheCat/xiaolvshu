package com.xiaohongshu.note.service;

import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import com.xiaohongshu.note.service.impl.NoteUnlikePersistence;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteUnlikePersistenceTest {
    @Mock NoteLikeMapper likes;

    @Test
    void persistsLikeAndCollectionForSameUserAndNoteInOneBatch() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.opsForHash()).thenReturn(hashes);
        when(values.get(anyString())).thenReturn(null);
        when(likes.lockNotes(List.of(42L))).thenReturn(List.of(42L));

        NoteUnlikePersistence persistence = new NoteUnlikePersistence(likes, redis);
        NoteUnlikeEvent like = new NoteUnlikeEvent(UUID.randomUUID(), 7L, 42L, NoteUnlikeEvent.Action.LIKE, 100L, 1L);
        NoteUnlikeEvent collect = new NoteUnlikeEvent(UUID.randomUUID(), 7L, 42L, NoteUnlikeEvent.Action.COLLECT, 101L, 1L);
        persistence.applyBatch(List.of(like, collect));

        verify(likes).insertLikes(List.of(like));
        verify(likes).insertCollections(List.of(collect));
    }
}
