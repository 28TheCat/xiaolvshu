package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.protocol.CanalEntry.Column;
import com.alibaba.otter.canal.protocol.CanalEntry.Entry;
import com.alibaba.otter.canal.protocol.CanalEntry.EntryType;
import com.alibaba.otter.canal.protocol.CanalEntry.EventType;
import com.alibaba.otter.canal.protocol.CanalEntry.RowChange;
import com.alibaba.otter.canal.protocol.CanalEntry.RowData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.FindNoteContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindNoteContentRspDTO;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.service.SearchService;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Projects MySQL note metadata and KV content changes into the search index. */
@Component
public class NoteCanalChangeHandler implements CanalChangeHandler {

    private static final Logger log = LoggerFactory.getLogger(NoteCanalChangeHandler.class);
    private static final String NOTE_TABLE = "t_note";

    private final SearchService searchService;
    private final KeyValueFeignApi keyValue;
    private final ObjectMapper objectMapper;

    public NoteCanalChangeHandler(SearchService searchService, KeyValueFeignApi keyValue,
            ObjectMapper objectMapper) {
        this.searchService = searchService;
        this.keyValue = keyValue;
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(Entry entry) throws Exception {
        if (entry.getEntryType() != EntryType.ROWDATA
                || !NOTE_TABLE.equalsIgnoreCase(entry.getHeader().getTableName())) {
            return;
        }

        RowChange change = RowChange.parseFrom(entry.getStoreValue());
        for (RowData row : change.getRowDatasList()) {
            if (change.getEventType() == EventType.DELETE) {
                Map<String, String> before = values(row.getBeforeColumnsList());
                String id = before.get("id");
                if (id != null && !id.isBlank()) {
                    searchService.delete(documentId(id));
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

    private void index(Map<String, String> row) throws Exception {
        String noteId = row.get("id");
        if (noteId == null || noteId.isBlank()) {
            throw new IllegalArgumentException("Canal t_note row is missing its id");
        }
        if (!"0".equals(row.get("visible"))) {
            searchService.delete(documentId(noteId));
            return;
        }

        String content = "";
        String contentUuid = row.get("content_uuid");
        if (contentUuid != null && !contentUuid.isBlank()) {
            FindNoteContentReqDTO request = new FindNoteContentReqDTO();
            request.setUuid(UUID.fromString(contentUuid));
            Response<FindNoteContentRspDTO> response = keyValue.findNoteContent(request);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                throw new IllegalStateException("KV did not return content for note " + noteId);
            }
            content = response.getData().getContent();
        }

        List<String> tags = new ArrayList<>();
        String topicName = row.get("topic_name");
        if (topicName != null && !topicName.isBlank()) {
            tags.add(topicName.strip());
        }
        content = extractSearchableContent(content, tags);
        String title = row.get("title");
        if (title == null || title.isBlank()) {
            log.warn("Skipping note {} with an empty title", noteId);
            return;
        }
        Instant publishedAt = parseTime(row.get("create_time"));
        searchService.upsert(documentId(noteId), new SearchDocumentRequest("note", title, content,
                tags.stream().distinct().toList(), row.get("creator_id"), publishedAt));
    }

    private String extractSearchableContent(String storedContent, List<String> tags) throws Exception {
        if (storedContent == null || storedContent.isBlank()) {
            return "";
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(storedContent);
        } catch (Exception notJson) {
            return storedContent;
        }
        if (root == null || !root.isObject()) {
            return storedContent;
        }
        JsonNode body = root.get("content");
        JsonNode contentTags = root.get("tags");
        if (contentTags != null && contentTags.isArray()) {
            contentTags.forEach(tag -> {
                if (tag.isTextual() && !tag.asText().isBlank()) {
                    tags.add(tag.asText().strip());
                }
            });
        }
        return body != null && body.isTextual() ? body.asText() : storedContent;
    }

    private Instant parseTime(String value) {
        if (value == null || value.isBlank()) {
            return Instant.now();
        }
        try {
            return Instant.parse(value);
        } catch (Exception ignored) {
            return LocalDateTime.parse(value.replace(' ', 'T')).atZone(ZoneId.systemDefault()).toInstant();
        }
    }

    private Map<String, String> values(List<Column> columns) {
        Map<String, String> values = new LinkedHashMap<>();
        for (Column column : columns) {
            values.put(column.getName().toLowerCase(Locale.ROOT), column.getIsNull() ? null : column.getValue());
        }
        return values;
    }

    private String documentId(String noteId) {
        return "note:" + noteId;
    }
}
