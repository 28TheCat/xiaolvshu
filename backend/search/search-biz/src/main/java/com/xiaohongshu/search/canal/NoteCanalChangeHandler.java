package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.protocol.CanalEntry.Column;
import com.alibaba.otter.canal.protocol.CanalEntry.Entry;
import com.alibaba.otter.canal.protocol.CanalEntry.EntryType;
import com.alibaba.otter.canal.protocol.CanalEntry.EventType;
import com.alibaba.otter.canal.protocol.CanalEntry.RowChange;
import com.alibaba.otter.canal.protocol.CanalEntry.RowData;
import com.xiaohongshu.search.domain.NoteSearchDocument;
import com.xiaohongshu.search.domain.UserSearchDocument;
import com.xiaohongshu.search.service.SearchService;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Projects public MySQL note metadata into the search index. */
@Component
public class NoteCanalChangeHandler implements CanalChangeHandler {

    private static final Logger log = LoggerFactory.getLogger(NoteCanalChangeHandler.class);
    private static final String NOTE_TABLE = "t_note";
    private static final String NOTE_LIKE_COUNT_TABLE = "t_note_like_count";

    private final SearchService searchService;
    public NoteCanalChangeHandler(SearchService searchService) {
        this.searchService = searchService;
    }

    @Override
    public void handle(Entry entry) throws Exception {
        if (entry.getEntryType() != EntryType.ROWDATA) {
            return;
        }
        String tableName = entry.getHeader().getTableName();
        if (NOTE_LIKE_COUNT_TABLE.equalsIgnoreCase(tableName)) {
            updateLikeCounts(entry);
            return;
        }
        if (!NOTE_TABLE.equalsIgnoreCase(tableName)) return;

        RowChange change = RowChange.parseFrom(entry.getStoreValue());
        for (RowData row : change.getRowDatasList()) {
            if (change.getEventType() == EventType.DELETE) {
                Map<String, String> before = values(row.getBeforeColumnsList());
                String id = before.get("id");
                if (id != null && !id.isBlank()) {
                    searchService.deleteNote(id);
                }
            } else if (change.getEventType() == EventType.INSERT
                    || change.getEventType() == EventType.UPDATE) {
                Map<String, String> after = values(row.getAfterColumnsList());
                if (change.getEventType() == EventType.UPDATE) {
                    Map<String, String> merged = values(row.getBeforeColumnsList());
                    merged.putAll(after);
                    after = merged;
                }
                index(after);
            }
        }
    }

    private void updateLikeCounts(Entry entry) throws Exception {
        RowChange change = RowChange.parseFrom(entry.getStoreValue());
        if (change.getEventType() != EventType.INSERT && change.getEventType() != EventType.UPDATE) return;
        for (RowData row : change.getRowDatasList()) {
            Map<String, String> columns = values(row.getBeforeColumnsList());
            columns.putAll(values(row.getAfterColumnsList()));
            String noteId = columns.get("note_id");
            if (noteId != null && !noteId.isBlank()) {
                searchService.updateNoteLikeTotal(noteId, parseInteger(columns.get("like_total"), 0));
            }
        }
    }

    private void index(Map<String, String> row) throws Exception {
        String noteId = row.get("id");
        if (noteId == null || noteId.isBlank()) {
            throw new IllegalArgumentException("Canal t_note row is missing its id");
        }
        if (!"0".equals(row.get("visible")) || !"1".equals(row.get("status"))) {
            searchService.deleteNote(noteId);
            return;
        }

        String title = row.get("title");
        if (title == null || title.isBlank()) {
            log.warn("Skipping note {} with an empty title", noteId);
            return;
        }
        NoteSearchDocument document = new NoteSearchDocument();
        document.setNoteId(Long.parseLong(noteId));
        document.setCover(extractCover(row.get("img_uris")));
        document.setTitle(title.strip());
        document.setTopic(row.getOrDefault("topic", row.getOrDefault("topic_name", "")));
        UserSearchDocument creator = row.get("creator_id") == null ? null
                : searchService.findUserForNote(row.get("creator_id"));
        document.setCreatorNickname(valueOrEmpty(row.get("creator_nickname") != null
                ? row.get("creator_nickname") : creator == null ? null : creator.getNickname()));
        document.setCreatorAvatar(valueOrEmpty(row.get("creator_avatar") != null
                ? row.get("creator_avatar") : creator == null ? null : creator.getAvatar()));
        document.setCreatorId(parseLong(row.get("creator_id")));
        document.setType(parseInteger(row.get("type"), 0));
        document.setCreateTime(parseTime(row.get("create_time")));
        document.setUpdateTime(parseTime(row.get("update_time")));
        document.setLikeTotal(parseOptionalInteger(row.get("like_total")));
        document.setCollectTotal(parseOptionalInteger(row.get("collect_total")));
        document.setCommentTotal(parseOptionalInteger(row.get("comment_total")));
        searchService.upsertNote(document);
    }

    private LocalDateTime parseTime(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDateTime.parse(value.replace(' ', 'T'));
        } catch (Exception ignored) {
            return Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
    }

    private String extractCover(String value) {
        if (value == null || value.isBlank()) return "";
        return value.split(",", 2)[0].strip();
    }

    private Integer parseInteger(String value, int fallback) {
        try { return value == null ? fallback : Integer.parseInt(value); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private Integer parseOptionalInteger(String value) {
        try { return value == null ? null : Integer.parseInt(value); }
        catch (NumberFormatException ignored) { return null; }
    }

    private Long parseLong(String value) {
        try { return value == null ? null : Long.parseLong(value); }
        catch (NumberFormatException ignored) { return null; }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.strip();
    }

    private Map<String, String> values(List<Column> columns) {
        Map<String, String> values = new LinkedHashMap<>();
        for (Column column : columns) {
            values.put(column.getName().toLowerCase(Locale.ROOT), column.getIsNull() ? null : column.getValue());
        }
        return values;
    }

}
