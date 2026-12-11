package com.xiaohongshu.common.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Writes notification events to the caller's local database transaction. */
@Component
public class NotificationOutboxWriter {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public NotificationOutboxWriter(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void append(String source, String eventId, long recipientId, Long senderId,
                       int type, String title, Map<String, ?> payload) {
        if (recipientId <= 0 || senderId != null && senderId == recipientId) return;
        try {
            String body = json.writeValueAsString(Map.of("source", source, "eventId", eventId,
                    "recipientId", recipientId, "senderId", senderId == null ? 0L : senderId,
                    "type", type, "title", title, "payload", payload));
            jdbc.update("INSERT IGNORE INTO t_notification_outbox (source, event_id, recipient_id, body) VALUES (?, ?, ?, ?)",
                    source, eventId, recipientId, body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("serialize notification outbox event", e);
        }
    }

    public Long noteAuthor(long noteId) {
        List<Long> ids = jdbc.query("SELECT creator_id FROM t_note WHERE id=?", (rs, row) -> rs.getLong(1), noteId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    public Long commentAuthor(long commentId) {
        List<Long> ids = jdbc.query("SELECT user_id FROM t_comment WHERE id=?", (rs, row) -> rs.getLong(1), commentId);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
