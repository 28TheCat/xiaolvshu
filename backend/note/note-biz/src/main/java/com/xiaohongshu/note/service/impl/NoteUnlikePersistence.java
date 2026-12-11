package com.xiaohongshu.note.service.impl;

import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 批量持久化点赞关系；批内按用户和笔记合并操作。 */
@Service
public class NoteUnlikePersistence {
    private final NoteLikeMapper likes;

    public NoteUnlikePersistence(NoteLikeMapper likes) {
        this.likes = likes;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyBatch(List<NoteUnlikeEvent> batch) {
        if (batch == null || batch.isEmpty()) return;

        // RocketMQ orderly batch 已按队列顺序排列，保留该顺序；不要用各应用节点的本地时间重排。
        List<NoteUnlikeEvent> merged = mergeByUserAndNote(batch);
        if (merged.isEmpty()) return;

        List<Long> noteIds = merged.stream().map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        List<Long> existingNotes = likes.lockNotes(noteIds);
        if (existingNotes.isEmpty()) return;
        Set<Long> existingNoteIds = new HashSet<>(existingNotes);
        List<NoteUnlikeEvent> valid = merged.stream()
                .filter(event -> existingNoteIds.contains(event.noteId()))
                .toList();
        if (valid.isEmpty()) return;

        List<NoteUnlikeEvent> toLike = valid.stream()
                .filter(event -> event.action() == NoteUnlikeEvent.Action.LIKE)
                .toList();
        List<NoteUnlikeEvent> toUnlike = valid.stream()
                .filter(event -> event.action() == NoteUnlikeEvent.Action.UNLIKE)
                .toList();
        if (!toLike.isEmpty()) likes.insertLikes(toLike);
        if (!toUnlike.isEmpty()) likes.deleteLikes(toUnlike);
        List<Long> changedNoteIds = valid.stream().map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        likes.refreshLikeCounts(changedNoteIds);
    }

    private List<NoteUnlikeEvent> mergeByUserAndNote(List<NoteUnlikeEvent> events) {
        Map<UserNoteKey, List<NoteUnlikeEvent>> eventsByPair = new LinkedHashMap<>();
        Set<UUID> seenEventIds = new HashSet<>();
        for (NoteUnlikeEvent event : events) {
            if (seenEventIds.add(event.eventId())) {
                eventsByPair.computeIfAbsent(new UserNoteKey(event.userId(), event.noteId()), ignored -> new ArrayList<>())
                        .add(event);
            }
        }
        List<NoteUnlikeEvent> merged = new ArrayList<>();
        for (List<NoteUnlikeEvent> pairEvents : eventsByPair.values()) {
            // 每条事件表示一次点赞状态切换；偶数次抵消，奇数次只保留最后一次操作。
            if (pairEvents.size() % 2 != 0) merged.add(pairEvents.get(pairEvents.size() - 1));
        }
        return merged;
    }

    private record UserNoteKey(long userId, long noteId) {
    }
}
