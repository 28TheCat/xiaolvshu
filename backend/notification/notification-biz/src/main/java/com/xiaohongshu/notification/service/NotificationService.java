package com.xiaohongshu.notification.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.notification.dto.CreateNotificationRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class NotificationService {
    private static final List<String> TYPES = List.of("comments", "likes", "collections", "follows");
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public NotificationService(NamedParameterJdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional
    public long create(CreateNotificationRequest request) {
        String category = typeName(request.type());
        if (category == null) throw new IllegalArgumentException("Unsupported notification type");
        String payload = request.payload() == null ? "{}" : request.payload();
        Map<String, Object> fields = parsePayload(payload);
        jdbc.update("""
                INSERT INTO t_notification (recipient_id, sender_id, type, category, target_id, comment_id, title, event_key, payload, create_time)
                VALUES (:recipient, :sender, :type, :category, :targetId, :commentId, :title, :eventKey, :payload, CURRENT_TIMESTAMP(3))
                ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
                """, new MapSqlParameterSource().addValue("recipient", request.recipientId())
                .addValue("sender", request.senderId()).addValue("type", request.type())
                .addValue("category", category)
                .addValue("targetId", asLong(fields.get("target_id")))
                .addValue("commentId", asLong(fields.get("comment_id")))
                .addValue("title", request.title()).addValue("eventKey", request.eventKey()).addValue("payload", payload));
        return jdbc.queryForObject("SELECT id FROM t_notification WHERE recipient_id=:recipient AND event_key=:eventKey",
                Map.of("recipient", request.recipientId(), "eventKey", request.eventKey()), Long.class);
    }

    public Map<String, Object> list(long userId, String type, int page, int limit) {
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT id, sender_id AS from_user_auto_id, type, title, payload, target_id, comment_id, is_read, create_time AS created_at
                FROM t_notification
                WHERE recipient_id=:userId AND category=:category AND deleted_at IS NULL
                ORDER BY create_time DESC, id DESC LIMIT :limit OFFSET :offset
                """, new MapSqlParameterSource().addValue("userId", userId).addValue("category", type)
                .addValue("limit", limit).addValue("offset", (long)(page - 1) * limit));
        for (Map<String, Object> item : items) {
            Object raw = item.remove("payload");
            if (raw != null) {
                try {
                    Map<String, Object> payload = mapper.readValue(raw.toString(), new TypeReference<>() {});
                    payload.forEach(item::putIfAbsent);
                } catch (Exception ignored) { item.put("payload", raw); }
            }
            Object read = item.get("is_read");
            if (read instanceof Number number) item.put("is_read", number.intValue());
            // BIGINT identifiers must remain strings in JSON to avoid JavaScript precision loss.
            item.replaceAll((key, value) -> (key.equals("id") || key.endsWith("_id")) && value instanceof Number
                    ? value.toString() : value);
        }
        return Map.of("notifications", items);
    }

    public long unreadCount(long userId) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM t_notification WHERE recipient_id=:userId AND is_read=0 AND deleted_at IS NULL",
                Map.of("userId", userId), Long.class);
        return count == null ? 0 : count;
    }

    public Map<String, Long> unreadCountByType(long userId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        jdbc.query("SELECT type, COUNT(*) AS amount FROM t_notification WHERE recipient_id=:userId AND is_read=0 AND deleted_at IS NULL GROUP BY type",
                Map.of("userId", userId), rs -> {
                    String name = typeName(rs.getInt("type"));
                    if (name != null) counts.merge(name, rs.getLong("amount"), Long::sum);
                });
        TYPES.forEach(type -> counts.putIfAbsent(type, 0L));
        counts.put("total", counts.values().stream().mapToLong(Long::longValue).sum());
        return counts;
    }

    public void markRead(long userId, long id) {
        jdbc.update("UPDATE t_notification SET is_read=1, read_at=COALESCE(read_at,CURRENT_TIMESTAMP(3)) WHERE id=:id AND recipient_id=:userId AND deleted_at IS NULL",
                Map.of("id", id, "userId", userId));
    }

    public void markAllRead(long userId) {
        jdbc.update("UPDATE t_notification SET is_read=1, read_at=COALESCE(read_at,CURRENT_TIMESTAMP(3)) WHERE recipient_id=:userId AND is_read=0 AND deleted_at IS NULL",
                Map.of("userId", userId));
    }

    public void delete(long userId, long id) {
        jdbc.update("UPDATE t_notification SET deleted_at=COALESCE(deleted_at,CURRENT_TIMESTAMP(3)) WHERE id=:id AND recipient_id=:userId",
                Map.of("id", id, "userId", userId));
    }

    private String typeName(int code) {
        return switch (code) { case 1, 5, 8 -> "comments"; case 2 -> "likes"; case 3 -> "follows"; case 4 -> "collections"; default -> null; };
    }

    private Map<String, Object> parsePayload(String payload) {
        try { return mapper.readValue(payload, new TypeReference<>() {}); }
        catch (Exception e) { throw new IllegalArgumentException("Notification payload must be a JSON object", e); }
    }

    private Long asLong(Object value) {
        if (value == null) return null;
        try { return value instanceof Number number ? number.longValue() : Long.valueOf(value.toString()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Notification IDs in payload must be integer strings", e); }
    }
}
