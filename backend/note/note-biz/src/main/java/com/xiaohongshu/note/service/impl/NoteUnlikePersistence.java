package com.xiaohongshu.note.service.impl;

import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 批量持久化点赞关系，同一笔记的关系变更由笔记行锁串行化。 */
@Service
public class NoteUnlikePersistence {
    private final NoteLikeMapper likes;

    public NoteUnlikePersistence(NoteLikeMapper likes) {
        this.likes = likes;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyBatch(List<NoteUnlikeEvent> batch) {
        if (batch == null || batch.isEmpty()) return;

        List<NoteUnlikeEvent> ordered = batch.stream()
                .sorted(Comparator.comparingLong(NoteUnlikeEvent::occurredAt))
                .toList();
        List<NoteUnlikeEvent> merged = mergeByUserAndNote(ordered);
        if (merged.isEmpty()) return;

        List<Long> noteIds = merged.stream().map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        List<Long> existingNotes = likes.lockNotes(noteIds);
        if (existingNotes.isEmpty()) return;
        Map<Long, Boolean> existing = new LinkedHashMap<>();
        existingNotes.forEach(id -> existing.put(id, true));
        List<NoteUnlikeEvent> valid = merged.stream()
                .filter(event -> existing.containsKey(event.noteId()))
                .toList();
        if (valid.isEmpty()) return;

        // 同一笔记的多用户操作仍可分别批量写入，事务内锁定笔记并统一刷新计数。
        List<Long> changedNoteIds = valid.stream().map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        List<NoteUnlikeEvent> toLike = valid.stream()
                .filter(event -> event.action() == NoteUnlikeEvent.Action.LIKE)
                .toList();
        List<NoteUnlikeEvent> toUnlike = valid.stream()
                .filter(event -> event.action() == NoteUnlikeEvent.Action.UNLIKE)
                .toList();
        if (!toLike.isEmpty()) likes.insertLikes(toLike);
        if (!toUnlike.isEmpty()) likes.deleteLikes(toUnlike);
        likes.refreshLikeCounts(changedNoteIds);
    }

    private List<NoteUnlikeEvent> mergeByUserAndNote(List<NoteUnlikeEvent> events) {
        Map<UserNoteKey, List<NoteUnlikeEvent>> eventsByPair = new LinkedHashMap<>();
        java.util.Set<java.util.UUID> seenEventIds = new java.util.HashSet<>();
        for (NoteUnlikeEvent event : events) {
            if (!seenEventIds.add(event.eventId())) continue;
            eventsByPair.computeIfAbsent(new UserNoteKey(event.userId(), event.noteId()), ignored -> new ArrayList<>())
                    .add(event);
        }
        List<NoteUnlikeEvent> merged = new ArrayList<>();
        for (List<NoteUnlikeEvent> pairEvents : eventsByPair.values()) {
            // 每条消息表示一次成功的状态切换，故偶数次回到批次开始时状态。
            if (pairEvents.size() % 2 != 0) merged.add(pairEvents.get(pairEvents.size() - 1));
        }
        return merged;
    }

    private record UserNoteKey(long userId, long noteId) {
    }
}
