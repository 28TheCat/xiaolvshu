package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.enums.NoteStatusEnum;
import com.xiaohongshu.note.security.NoteAuditAccess;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Protected endpoints for moderation decisions. */
@RestController
@RequestMapping("/admin/posts-audit")
public class NoteAuditController {
    private final NoteAuditAccess auditAccess;
    private final NoteDOMapper notes;
    private final com.xiaohongshu.note.service.impl.NoteServiceImpl noteService;
    @Autowired private NotificationOutboxWriter notificationOutbox;

    public NoteAuditController(NoteAuditAccess auditAccess, NoteDOMapper notes,
            com.xiaohongshu.note.service.impl.NoteServiceImpl noteService) {
        this.auditAccess = auditAccess;
        this.notes = notes;
        this.noteService = noteService;
    }

    @GetMapping
    public Response<?> list(@RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) Integer status) {
        auditAccess.requireAuditAccess(userId);
        if (page < 1 || limit < 1 || limit > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        int persistedStatus = status == null ? NoteStatusEnum.BE_EXAMINE.getCode()
                : status == NoteStatusEnum.API_PENDING ? NoteStatusEnum.BE_EXAMINE.getCode() : status;
        long total = notes.countAuditQueue(persistedStatus);
        var items = notes.selectAuditQueue((page - 1) * limit, limit, persistedStatus).stream()
                .map(n -> java.util.Map.of("id", n.getId(), "title", n.getTitle() == null ? "" : n.getTitle(),
                        "user_id", n.getCreatorId(), "user_display_id", n.getCreatorId(),
                        "created_at", n.getCreateTime() == null ? "" : n.getCreateTime().toString(),
                        "status", NoteStatusEnum.toApiCode(n.getStatus())))
                .toList();
        return Response.success(java.util.Map.of("data", items, "pagination",
                java.util.Map.of("page", page, "limit", limit, "total", total)));
    }

    @PutMapping("/{noteId}/approve")
    @Transactional(rollbackFor = Exception.class)
    public Response<?> approve(@RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable long noteId) {
        auditAccess.requireAuditAccess(userId);
        if (noteId <= 0 || notes.transitionStatus(noteId, NoteStatusEnum.BE_EXAMINE.getCode(),
                NoteStatusEnum.NORMAL.getCode(), null) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "笔记不处于待审核状态");
        }
        var note = notes.selectByPrimaryKey(noteId);
        for (Long recipientId : notes.selectMentionUserIds(noteId)) {
            notificationOutbox.append("note-mention", noteId + ":" + recipientId, recipientId,
                    note.getCreatorId(), 8, "有人在笔记中提及了你", java.util.Map.of("noteId", noteId));
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { noteService.evictAuditCache(noteId); }
        });
        return Response.success();
    }

    @PutMapping("/{noteId}/reject")
    public Response<?> reject(@RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @PathVariable long noteId) {
        auditAccess.requireAuditAccess(userId);
        transition(noteId, NoteStatusEnum.REJECTED.getCode());
        return Response.success();
    }

    private void transition(long noteId, int targetStatus) {
        if (noteId <= 0 || notes.transitionStatus(noteId, NoteStatusEnum.BE_EXAMINE.getCode(), targetStatus, null) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "笔记不处于待审核状态");
        }
        noteService.evictAuditCache(noteId);
    }
}
