package com.xiaohongshu.note.service.impl;

import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import com.xiaohongshu.common.constant.RedisKeyConstants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.beans.factory.annotation.Autowired;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;

/** 批量持久化点赞关系；批内按用户和笔记合并操作。 */
@Service
public class NoteUnlikePersistence {
    private final NoteLikeMapper likes;
    private final StringRedisTemplate redis;
    @Autowired private NotificationOutboxWriter notificationOutbox;

    public NoteUnlikePersistence(NoteLikeMapper likes, StringRedisTemplate redis) {
        this.likes = likes;
        this.redis = redis;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyBatch(List<NoteUnlikeEvent> batch) {
        if (batch == null || batch.isEmpty()) return;

        // RocketMQ orderly batch 已按队列顺序排列，保留该顺序；不要用各应用节点的本地时间重排。
        List<NoteUnlikeEvent> merged = mergeByUserAndNote(batch).stream()
                .filter(this::isNewerThanWatermark)
                .toList();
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
        Set<UserNoteKey> alreadyLiked = new HashSet<>();
        toLike.stream().filter(e -> likes.countLike(e.userId(), e.noteId()) > 0)
                .forEach(e -> alreadyLiked.add(new UserNoteKey(e.userId(), e.noteId(), false)));
        if (!toLike.isEmpty()) likes.insertLikes(toLike);
        if (!toUnlike.isEmpty()) likes.deleteLikes(toUnlike);
        List<NoteUnlikeEvent> toCollect = valid.stream().filter(event -> event.action() == NoteUnlikeEvent.Action.COLLECT).toList();
        Set<UserNoteKey> alreadyCollected = new HashSet<>();
        toCollect.stream().filter(e -> likes.countActiveCollection(e.userId(), e.noteId()) > 0)
                .forEach(e -> alreadyCollected.add(new UserNoteKey(e.userId(), e.noteId(), true)));
        List<NoteUnlikeEvent> toUncollect = valid.stream().filter(event -> event.action() == NoteUnlikeEvent.Action.UNCOLLECT).toList();
        if (!toCollect.isEmpty()) {
            likes.deleteInactiveCollectionEvents(toCollect);
            likes.insertCollections(toCollect);
        }
        for (NoteUnlikeEvent event : toLike) {
            if (!alreadyLiked.contains(new UserNoteKey(event.userId(), event.noteId(), false))) {
                Long author = notificationOutbox == null ? null : notificationOutbox.noteAuthor(event.noteId());
                if (author != null) notificationOutbox.append("note-like", event.eventId().toString(), author,
                        event.userId(), 2, "有人赞了你的笔记", Map.of("noteId", event.noteId()));
            }
        }
        for (NoteUnlikeEvent event : toCollect) {
            if (alreadyCollected.contains(new UserNoteKey(event.userId(), event.noteId(), true))) continue;
            Long author = notificationOutbox == null ? null : notificationOutbox.noteAuthor(event.noteId());
            if (author != null) notificationOutbox.append("note-collection", event.eventId().toString(), author,
                    event.userId(), 4, "有人收藏了你的笔记", Map.of("noteId", event.noteId()));
        }
        if (!toUncollect.isEmpty()) likes.deactivateCollections(toUncollect);
        List<Long> changedLikeIds = valid.stream().filter(e -> e.action() == NoteUnlikeEvent.Action.LIKE || e.action() == NoteUnlikeEvent.Action.UNLIKE).map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        List<Long> changedCollectIds = valid.stream().filter(e -> e.action() == NoteUnlikeEvent.Action.COLLECT || e.action() == NoteUnlikeEvent.Action.UNCOLLECT).map(NoteUnlikeEvent::noteId).distinct().sorted().toList();
        if (!changedLikeIds.isEmpty()) likes.refreshLikeCounts(changedLikeIds);
        rememberVersionsAfterCommit(valid);
        if (!changedCollectIds.isEmpty()) {
            Runnable invalidateCounts = () -> changedCollectIds.forEach(id -> redis.opsForHash().delete("count:note:" + id, "collectTotal"));
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { invalidateCounts.run(); }
                });
            } else invalidateCounts.run();
        }
    }

    private List<NoteUnlikeEvent> mergeByUserAndNote(List<NoteUnlikeEvent> events) {
        Map<UserNoteKey, NoteUnlikeEvent> latestByPair = new LinkedHashMap<>();
        Set<UUID> seenEventIds = new HashSet<>();
        for (NoteUnlikeEvent event : events) {
            if (seenEventIds.add(event.eventId())) {
                // Like and collection are independent relations for the same user-note pair.
                UserNoteKey key = new UserNoteKey(event.userId(), event.noteId(), isCollection(event));
                NoteUnlikeEvent previous = latestByPair.get(key);
                if (previous == null || event.orderingVersion() >= previous.orderingVersion()) {
                    latestByPair.put(key, event);
                }
            }
        }
        return new ArrayList<>(latestByPair.values());
    }

    private boolean isNewerThanWatermark(NoteUnlikeEvent event) {
        String key = isCollection(event) ? RedisKeyConstants.buildNoteCollectDbSequenceKey(event.noteId(), event.userId())
                : RedisKeyConstants.buildNoteLikeDbSequenceKey(event.noteId(), event.userId());
        String stored = redis.opsForValue().get(key);
        if (stored == null) return true;
        try {
            return event.orderingVersion() > Long.parseLong(stored);
        } catch (NumberFormatException invalidWatermark) {
            throw new IllegalStateException("点赞关系乱序校验版本无效, key: " + key, invalidWatermark);
        }
    }

    private static boolean isCollection(NoteUnlikeEvent event) {
        return event.action() == NoteUnlikeEvent.Action.COLLECT || event.action() == NoteUnlikeEvent.Action.UNCOLLECT;
    }

    private void rememberVersionsAfterCommit(List<NoteUnlikeEvent> events) {
        Runnable remember = () -> events.forEach(event -> redis.opsForValue().set(
                (isCollection(event) ? RedisKeyConstants.buildNoteCollectDbSequenceKey(event.noteId(), event.userId())
                        : RedisKeyConstants.buildNoteLikeDbSequenceKey(event.noteId(), event.userId())),
                Long.toString(event.orderingVersion())));
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            remember.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                remember.run();
            }
        });
    }

    private record UserNoteKey(long userId, long noteId, boolean collection) {
    }
}
