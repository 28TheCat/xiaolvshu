package com.xiaohongshu.notification.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.notification.dto.CreateNotificationRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificationService {
    private static final List<String> TYPES = List.of("comments", "likes", "collections", "follows");
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final KeyValueFeignApi keyValue;

    public NotificationService(NamedParameterJdbcTemplate jdbc, ObjectMapper mapper, KeyValueFeignApi keyValue) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.keyValue = keyValue;
    }

    @Transactional
    public long create(CreateNotificationRequest request) {
        String category = typeName(request.type());
        if (category == null) throw new IllegalArgumentException("Unsupported notification type");
        String payload = request.payload() == null ? "{}" : request.payload();
        Map<String, Object> fields = parsePayload(payload);
        jdbc.update("""
                INSERT INTO t_notification (recipient_id, sender_id, type, category, target_id, comment_id, title, event_key, source, source_event_id, payload, create_time)
                VALUES (:recipient, :sender, :type, :category, :targetId, :commentId, :title, :eventKey, 'api', :eventKey, :payload, CURRENT_TIMESTAMP(3))
                ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
                """, new MapSqlParameterSource().addValue("recipient", request.recipientId())
                .addValue("sender", request.senderId()).addValue("type", request.type())
                .addValue("category", category)
                .addValue("targetId", asLongStrict(fields.get("target_id")))
                .addValue("commentId", asLongStrict(fields.get("comment_id")))
                .addValue("title", request.title()).addValue("eventKey", request.eventKey()).addValue("payload", payload));
        return jdbc.queryForObject("SELECT id FROM t_notification WHERE recipient_id=:recipient AND event_key=:eventKey",
                Map.of("recipient", request.recipientId(), "eventKey", request.eventKey()), Long.class);
    }

    /** Called by the RocketMQ listener; returning means the notification transaction committed. */
    @Transactional(rollbackFor = Exception.class)
    public void createFromOutbox(JsonNode event) {
        String source = requiredText(event, "source");
        String eventId = requiredText(event, "eventId");
        long recipient = event.path("recipientId").asLong();
        long senderValue = event.path("senderId").asLong();
        int type = event.path("type").asInt();
        String title = requiredText(event, "title");
        if (recipient <= 0 || typeName(type) == null) throw new IllegalArgumentException("invalid notification event");
        JsonNode body = event.path("payload");
        String payload = body.isMissingNode() || body.isNull() ? "{}" : body.toString();
        Map<String, Object> fields = parsePayload(payload);
        jdbc.update("""
                INSERT INTO t_notification (recipient_id,sender_id,type,category,target_id,comment_id,title,event_key,source,source_event_id,payload,create_time)
                VALUES (:recipient,:sender,:type,:category,:targetId,:commentId,:title,:eventKey,:source,:sourceEventId,:payload,CURRENT_TIMESTAMP(3))
                ON DUPLICATE KEY UPDATE id=id
                """, new MapSqlParameterSource().addValue("recipient", recipient)
                .addValue("sender", senderValue == 0 ? null : senderValue).addValue("type", type)
                .addValue("category", typeName(type)).addValue("targetId", asLongStrict(fields.get("noteId")))
                .addValue("commentId", asLongStrict(fields.get("commentId"))).addValue("title", title)
                .addValue("eventKey", source + ":" + eventId + ":" + recipient).addValue("source", source)
                .addValue("sourceEventId", eventId).addValue("payload", payload));
    }

    private static String requiredText(JsonNode node, String field) {
        String value = node.path(field).asText();
        if (value == null || value.isBlank() || "null".equals(value)) throw new IllegalArgumentException("missing " + field);
        return value;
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
        enrich(items, userId);
        return Map.of("notifications", items);
    }

    /** Batch hydrates the current page from shared MySQL metadata and KV comment content. */
    private void enrich(List<Map<String, Object>> items, long viewerId) {
        if (items.isEmpty()) return;
        Set<Long> senderIds = ids(items, "from_user_auto_id");
        Set<Long> noteIds = ids(items, "target_id");
        Set<Long> commentIds = ids(items, "comment_id");
        Map<Long, Map<String, Object>> users = fetchUsers(senderIds);
        Map<Long, Map<String, Object>> notes = fetchNotes(noteIds);
        Map<Long, Map<String, Object>> comments = fetchComments(commentIds);
        Set<Long> parentIds = comments.values().stream().map(c -> asLong(c.get("parent_id")))
                .filter(Objects::nonNull).collect(Collectors.toSet());
        comments.putAll(fetchComments(parentIds));
        Map<Long, String> contents = fetchCommentContents(comments.values());
        Set<Long> likedCommentIds = fetchLikedComments(viewerId, commentIds);

        for (Map<String, Object> item : items) {
            Long senderId = asLong(item.get("from_user_auto_id"));
            Map<String, Object> user = users.get(senderId);
            if (user != null) {
                item.put("from_user_id", user.get("xiaohongshu_id"));
                item.put("from_nickname", user.get("nickname"));
                item.put("from_avatar", user.get("avatar"));
                item.put("from_verified", 0);
                item.put("follow_count", user.get("following_total"));
                item.put("fans_count", user.get("fans_total"));
            }
            Long noteId = firstId(item, "target_id", "noteId", "note_id");
            if (noteId != null) {
                item.put("target_id", noteId.toString());
                Map<String, Object> note = notes.computeIfAbsent(noteId, id -> fetchNotes(Set.of(id)).get(id));
                if (note != null) {
                    item.put("post_author_id", stringId(note.get("creator_id")));
                    item.put("post_image", firstImage(note.get("img_uris")));
                    item.putIfAbsent("target_type", 1);
                }
            }
            Long commentId = firstId(item, "comment_id", "commentId");
            if (commentId != null) {
                item.put("comment_id", commentId.toString());
                Map<String, Object> comment = comments.get(commentId);
                if (comment != null) {
                    item.put("comment_content", contents.get(commentId));
                    item.put("comment_like_count", comment.get("like_total"));
                    item.put("comment_is_liked", likedCommentIds.contains(commentId) ? 1 : 0);
                    Long parentId = asLong(comment.get("parent_id"));
                    if (parentId != null) item.put("parent_comment_content", contents.get(parentId));
                }
            }
        }
    }

    private Map<Long, Map<String, Object>> fetchUsers(Set<Long> ids) {
        if (ids.isEmpty()) return new HashMap<>();
        return jdbc.queryForList("""
                SELECT u.id, u.xiaohongshu_id, u.nickname, u.avatar,
                       COALESCE(c.following_total, 0) AS following_total, COALESCE(c.fans_total, 0) AS fans_total
                FROM t_user u LEFT JOIN t_user_count c ON c.user_id=u.id
                WHERE u.id IN (:ids)
                """, Map.of("ids", ids)).stream().collect(Collectors.toMap(r -> asLong(r.get("id")), Function.identity(), (a,b) -> a));
    }

    private Map<Long, Map<String, Object>> fetchNotes(Set<Long> ids) {
        if (ids.isEmpty()) return new HashMap<>();
        return jdbc.queryForList("SELECT id, creator_id, img_uris FROM t_note WHERE id IN (:ids)", Map.of("ids", ids))
                .stream().collect(Collectors.toMap(r -> asLong(r.get("id")), Function.identity(), (a,b) -> a));
    }

    private Map<Long, Map<String, Object>> fetchComments(Set<Long> ids) {
        if (ids.isEmpty()) return new HashMap<>();
        return jdbc.queryForList("""
                SELECT id, note_id, content_uuid, is_content_empty, like_total, parent_id, create_time
                FROM t_comment WHERE id IN (:ids)
                """, Map.of("ids", ids)).stream()
                .collect(Collectors.toMap(r -> asLong(r.get("id")), Function.identity(), (a,b) -> a));
    }

    private Map<Long, String> fetchCommentContents(Collection<Map<String, Object>> comments) {
        Map<Long, List<Map<String, Object>>> byNote = comments.stream()
                .filter(c -> c.get("content_uuid") != null && c.get("create_time") != null)
                .collect(Collectors.groupingBy(c -> asLong(c.get("note_id"))));
        Map<Long, String> result = new HashMap<>();
        byNote.forEach((noteId, rows) -> {
            List<FindCommentContentReqDTO> keys = rows.stream().map(c -> new FindCommentContentReqDTO(
                    ((LocalDateTime)c.get("create_time")).format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    c.get("content_uuid").toString())).toList();
            try {
                Response<List<FindCommentContentRspDTO>> response = keyValue.batchFindCommentContent(
                        new BatchFindCommentContentReqDTO(noteId, keys));
                if (response != null && response.isSuccess() && response.getData() != null) {
                    Map<String, String> content = response.getData().stream().filter(Objects::nonNull)
                            .collect(Collectors.toMap(FindCommentContentRspDTO::contentId, FindCommentContentRspDTO::content, (a,b) -> a));
                    rows.forEach(c -> {
                        Long id = asLong(c.get("id"));
                        if (!Boolean.TRUE.equals(c.get("is_content_empty"))) result.put(id, content.get(c.get("content_uuid").toString()));
                    });
                }
            } catch (RuntimeException ignored) { /* Keep the list available if KV is temporarily unavailable. */ }
        });
        return result;
    }

    private Set<Long> fetchLikedComments(long viewerId, Set<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        return jdbc.queryForList("SELECT comment_id FROM t_comment_like WHERE user_id=:viewer AND comment_id IN (:ids)",
                Map.of("viewer", viewerId, "ids", ids)).stream().map(r -> asLong(r.get("comment_id"))).collect(Collectors.toSet());
    }

    private Set<Long> ids(List<Map<String, Object>> rows, String field) {
        return rows.stream().map(r -> asLong(r.get(field))).filter(Objects::nonNull).collect(Collectors.toSet());
    }
    private Long firstId(Map<String, Object> row, String... keys) {
        for (String key : keys) { Long value = asLong(row.get(key)); if (value != null) return value; }
        return null;
    }
    private Long asLong(Object value) {
        if (value == null) return null;
        try { return value instanceof Number n ? n.longValue() : Long.valueOf(value.toString()); }
        catch (NumberFormatException ignored) { return null; }
    }
    private String stringId(Object value) { Long id = asLong(value); return id == null ? null : id.toString(); }
    private Object firstImage(Object value) {
        if (value == null) return null;
        return Arrays.stream(value.toString().split(",")).map(String::trim).filter(s -> !s.isBlank()).findFirst().orElse(null);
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

    private Long asLongStrict(Object value) {
        if (value == null) return null;
        try { return value instanceof Number number ? number.longValue() : Long.valueOf(value.toString()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Notification IDs in payload must be integer strings", e); }
    }
}
