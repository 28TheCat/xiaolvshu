package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.protocol.CanalEntry.Column;
import com.alibaba.otter.canal.protocol.CanalEntry.Entry;
import com.alibaba.otter.canal.protocol.CanalEntry.EntryType;
import com.alibaba.otter.canal.protocol.CanalEntry.EventType;
import com.alibaba.otter.canal.protocol.CanalEntry.RowChange;
import com.alibaba.otter.canal.protocol.CanalEntry.RowData;
import com.xiaohongshu.search.domain.UserSearchDocument;
import com.xiaohongshu.search.service.SearchService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Projects public user profile changes from t_user into the search index. */
@Component
public class UserCanalChangeHandler implements CanalChangeHandler {

    private static final Logger log = LoggerFactory.getLogger(UserCanalChangeHandler.class);
    private static final String USER_TABLE = "t_user";
    private static final String USER_COUNT_TABLE = "t_user_count";

    private final SearchService searchService;

    public UserCanalChangeHandler(SearchService searchService) {
        this.searchService = searchService;
    }

    @Override
    public void handle(Entry entry) throws Exception {
        if (entry.getEntryType() != EntryType.ROWDATA) {
            return;
        }
        String tableName = entry.getHeader().getTableName();
        if (USER_COUNT_TABLE.equalsIgnoreCase(tableName)) {
            updateFansCounts(entry);
            return;
        }
        if (!USER_TABLE.equalsIgnoreCase(tableName)) return;

        RowChange change = RowChange.parseFrom(entry.getStoreValue());
        for (RowData row : change.getRowDatasList()) {
            if (change.getEventType() == EventType.DELETE) {
                String id = values(row.getBeforeColumnsList()).get("id");
                if (id != null && !id.isBlank()) {
                    searchService.deleteUser(id);
                }
            } else if (change.getEventType() == EventType.INSERT || change.getEventType() == EventType.UPDATE) {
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

    private void updateFansCounts(Entry entry) throws Exception {
        RowChange change = RowChange.parseFrom(entry.getStoreValue());
        if (change.getEventType() != EventType.INSERT && change.getEventType() != EventType.UPDATE) return;
        for (RowData row : change.getRowDatasList()) {
            Map<String, String> columns = values(row.getBeforeColumnsList());
            columns.putAll(values(row.getAfterColumnsList()));
            String userId = columns.get("user_id");
            Integer fansTotal = parseInteger(columns.get("fans_total"));
            if (userId != null && !userId.isBlank() && fansTotal != null) {
                searchService.updateUserFansTotal(userId, fansTotal);
            }
        }
    }

    private void index(Map<String, String> row) {
        String id = row.get("id");
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Canal t_user row is missing its id");
        }
        if (!"0".equals(row.get("status")) || !"0".equals(row.get("is_deleted"))) {
            searchService.deleteUser(id);
            return;
        }

        String nickname = row.get("nickname");
        if (nickname == null || nickname.isBlank()) {
            log.warn("Skipping user {} with an empty nickname", id);
            searchService.deleteUser(id);
            return;
        }
        UserSearchDocument document = new UserSearchDocument();
        document.setUserId(Long.parseLong(id));
        document.setNickname(nickname.strip());
        document.setAvatar(valueOrEmpty(row.get("avatar")));
        document.setXiaohashuId(valueOrEmpty(row.get("xiaohongshu_id")));
        document.setNoteTotal(parseInteger(row.get("note_total")));
        document.setFansTotal(parseInteger(row.get("fans_total")));
        searchService.upsertUser(document);
    }

    private Integer parseInteger(String value) {
        try { return value == null ? null : Math.max(0, Integer.parseInt(value)); }
        catch (NumberFormatException invalid) { return null; }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.strip();
    }

    private Map<String, String> values(List<Column> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Column column : columns) {
            result.put(column.getName().toLowerCase(Locale.ROOT), column.getIsNull() ? null : column.getValue());
        }
        return result;
    }

}
