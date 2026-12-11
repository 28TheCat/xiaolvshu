package com.xiaohongshu.search.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.search.api.NoteSearchPage;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchDocumentView;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.api.UserSearchPage;
import com.xiaohongshu.search.domain.NoteSearchDocument;
import com.xiaohongshu.search.domain.NoteSearchDocumentRepository;
import com.xiaohongshu.search.domain.UserSearchDocument;
import com.xiaohongshu.search.domain.UserSearchDocumentRepository;
import com.xiaohongshu.search.service.SearchService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Service;

/** Search and indexing use cases for the dedicated note and user indices. */
@Service
public class SearchServiceImpl implements SearchService {
    private static final int MAX_PAGE_SIZE = 100;

    private final NoteSearchDocumentRepository noteRepository;
    private final UserSearchDocumentRepository userRepository;
    private final ElasticsearchOperations operations;
    private final ObjectMapper objectMapper;

    public SearchServiceImpl(NoteSearchDocumentRepository noteRepository, UserSearchDocumentRepository userRepository,
            ElasticsearchOperations operations, ObjectMapper objectMapper) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.operations = operations;
        this.objectMapper = objectMapper;
    }

    @Override
    public SearchPage search(String queryText, String type, String tag, int page, int size) {
        String keyword = normalize(queryText);
        String normalizedTag = normalize(tag);
        if ("user".equalsIgnoreCase(type)) {
            UserSearchPage userPage = searchUsers(keyword, page, size);
            List<SearchDocumentView> items = userPage.items().stream()
                    .map(user -> new SearchDocumentView(Long.toString(user.id()), "user", user.nickname(),
                            user.xiaohashuId(), List.of(), Long.toString(user.id()), null, user.score()))
                    .toList();
            return new SearchPage(items, new SearchPage.Pagination(page, size,
                    userPage.pagination().total(), userPage.pagination().pages()));
        }
        NoteSearchPage notePage = searchNotes(keyword, normalizedTag, type, page, size);
        List<SearchDocumentView> items = notePage.items().stream()
                .map(note -> new SearchDocumentView(Long.toString(note.id()), "note", note.title(), note.topic(),
                        note.topic() == null || note.topic().isBlank() ? List.of() : List.of(note.topic()),
                        null, note.createTime() == null ? null : note.createTime().toInstant(ZoneOffset.UTC),
                        note.score()))
                .toList();
        return new SearchPage(items, new SearchPage.Pagination(page, size,
                notePage.pagination().total(), notePage.pagination().pages()));
    }

    @Override
    public NoteSearchPage searchNotes(String queryText, int page, int size) {
        return searchNotes(queryText, null, "note", page, size);
    }

    private NoteSearchPage searchNotes(String queryText, String topic, String type, int page, int size) {
        validatePage(page, size);
        String keyword = normalize(queryText);
        String normalizedTopic = normalize(topic);
        if (keyword == null && normalizedTopic == null) {
            throw new IllegalArgumentException("q or topic is required");
        }
        StringQuery query = new StringQuery(buildNoteQuery(keyword, normalizedTopic, type),
                PageRequest.of(page - 1, size));
        query.addSort(Sort.by(Sort.Order.desc("_score")));
        SearchHits<NoteSearchDocument> hits = operations.search(query, NoteSearchDocument.class);
        List<NoteSearchPage.Item> items = hits.getSearchHits().stream().map(this::toNoteItem).toList();
        return new NoteSearchPage(items, new NoteSearchPage.Pagination(page, size, hits.getTotalHits(),
                (int) Math.ceil((double) hits.getTotalHits() / size)));
    }

    @Override
    public UserSearchPage searchUsers(String queryText, int page, int size) {
        validatePage(page, size);
        String keyword = normalize(queryText);
        if (keyword == null) {
            throw new IllegalArgumentException("q is required");
        }
        StringQuery query = new StringQuery(buildUserQuery(keyword), PageRequest.of(page - 1, size));
        query.addSort(Sort.by(Sort.Order.desc("fans_total")));
        SearchHits<UserSearchDocument> hits = operations.search(query, UserSearchDocument.class);
        List<UserSearchPage.Item> items = hits.getSearchHits().stream().map(this::toUserItem).toList();
        return new UserSearchPage(items, new UserSearchPage.Pagination(page, size, hits.getTotalHits(),
                (int) Math.ceil((double) hits.getTotalHits() / size)));
    }

    @Override
    public void upsertNote(NoteSearchDocument document) {
        String documentId = Long.toString(document.getNoteId());
        NoteSearchDocument previous = noteRepository.findById(documentId).orElse(null);
        Long previousCreatorId = previous == null ? null : previous.getCreatorId();
        if (previous != null) {
            if (document.getLikeTotal() == null) document.setLikeTotal(previous.getLikeTotal());
            if (document.getCollectTotal() == null) document.setCollectTotal(previous.getCollectTotal());
            if (document.getCommentTotal() == null) document.setCommentTotal(previous.getCommentTotal());
            if (document.getCreatorNickname() == null) document.setCreatorNickname(previous.getCreatorNickname());
            if (document.getCreatorAvatar() == null) document.setCreatorAvatar(previous.getCreatorAvatar());
            if (document.getCreatorId() == null) document.setCreatorId(previous.getCreatorId());
            if (document.getCreateTime() == null) document.setCreateTime(previous.getCreateTime());
            if (document.getUpdateTime() == null) document.setUpdateTime(previous.getUpdateTime());
            if (document.getCover() == null) document.setCover(previous.getCover());
            if (document.getTopic() == null) document.setTopic(previous.getTopic());
            if (document.getType() == null) document.setType(previous.getType());
        }
        if (document.getLikeTotal() == null) document.setLikeTotal(0);
        if (document.getCollectTotal() == null) document.setCollectTotal(0);
        if (document.getCommentTotal() == null) document.setCommentTotal(0);
        document.setDocumentId(documentId);
        noteRepository.save(document);
        reconcileUserNoteTotal(previousCreatorId);
        if (!java.util.Objects.equals(previousCreatorId, document.getCreatorId())) {
            reconcileUserNoteTotal(document.getCreatorId());
        }
    }

    @Override
    public void upsertUser(UserSearchDocument document) {
        String documentId = Long.toString(document.getUserId());
        UserSearchDocument previous = userRepository.findById(documentId).orElse(null);
        if (previous != null) {
            if (document.getNoteTotal() == null) document.setNoteTotal(previous.getNoteTotal());
            if (document.getFansTotal() == null) document.setFansTotal(previous.getFansTotal());
        }
        if (document.getNoteTotal() == null) document.setNoteTotal(0);
        if (document.getFansTotal() == null) document.setFansTotal(0);
        document.setDocumentId(documentId);
        userRepository.save(document);
        noteRepository.findAllByCreatorId(document.getUserId()).forEach(note -> {
            note.setCreatorNickname(document.getNickname());
            note.setCreatorAvatar(document.getAvatar());
            noteRepository.save(note);
        });
        reconcileUserNoteTotal(document.getUserId());
    }

    @Override
    public void updateUserFansTotal(String id, int fansTotal) {
        long userId = parseId(id);
        userRepository.findById(Long.toString(userId)).ifPresent(user -> {
            user.setFansTotal(Math.max(0, fansTotal));
            userRepository.save(user);
        });
    }

    @Override
    public void updateUserCounts(String id, int noteTotal, int fansTotal) {
        long userId = parseId(id);
        userRepository.findById(Long.toString(userId)).ifPresent(user -> {
            user.setNoteTotal(Math.max(0, noteTotal));
            user.setFansTotal(Math.max(0, fansTotal));
            userRepository.save(user);
        });
    }

    @Override
    public void updateNoteLikeTotal(String id, int likeTotal) {
        long noteId = parseId(id);
        noteRepository.findById(Long.toString(noteId)).ifPresent(note -> {
            note.setLikeTotal(Math.max(0, likeTotal));
            noteRepository.save(note);
        });
    }

    @Override
    public void updateNoteCounts(String id, int likeTotal, int collectTotal, int commentTotal) {
        long noteId = parseId(id);
        noteRepository.findById(Long.toString(noteId)).ifPresent(note -> {
            note.setLikeTotal(Math.max(0, likeTotal));
            note.setCollectTotal(Math.max(0, collectTotal));
            note.setCommentTotal(Math.max(0, commentTotal));
            noteRepository.save(note);
        });
    }

    @Override
    public UserSearchDocument findUserForNote(String id) {
        return userRepository.findById(Long.toString(parseId(id))).orElse(null);
    }

    @Override
    public void deleteNote(String id) {
        long noteId = parseId(id);
        Long creatorId = noteRepository.findById(Long.toString(noteId)).map(NoteSearchDocument::getCreatorId).orElse(null);
        noteRepository.deleteById(Long.toString(noteId));
        reconcileUserNoteTotal(creatorId);
    }

    @Override
    public void deleteUser(String id) {
        userRepository.deleteById(Long.toString(parseId(id)));
    }

    @Override
    public void upsert(String id, SearchDocumentRequest request) {
        upsert(id, request, false);
    }

    @Override
    public void upsert(String id, SearchDocumentRequest request, boolean isTop) {
        long numericId = parseId(id);
        if ("user".equalsIgnoreCase(request.type())) {
            UserSearchDocument document = new UserSearchDocument();
            document.setUserId(numericId);
            document.setNickname(request.title().strip());
            document.setXiaohashuId(request.content());
            document.setAvatar("");
            document.setNoteTotal(0);
            document.setFansTotal(0);
            upsertUser(document);
            return;
        }
        NoteSearchDocument document = new NoteSearchDocument();
        document.setNoteId(numericId);
        document.setTitle(request.title().strip());
        document.setTopic(request.tags() == null ? "" : String.join(" ", request.tags()));
        document.setCreatorNickname("");
        document.setCreatorAvatar("");
        document.setCover("");
        document.setType(0);
        LocalDateTime publishedAt = request.publishedAt() == null ? LocalDateTime.now()
                : LocalDateTime.ofInstant(request.publishedAt(), ZoneOffset.UTC);
        document.setCreateTime(publishedAt);
        document.setUpdateTime(publishedAt);
        document.setLikeTotal(0);
        document.setCollectTotal(0);
        document.setCommentTotal(0);
        upsertNote(document);
    }

    @Override
    public void delete(String id) {
        String normalized = id.startsWith("note:") || id.startsWith("user:") ? id.substring(id.indexOf(':') + 1) : id;
        if (id.startsWith("user:")) {
            deleteUser(normalized);
        } else {
            deleteNote(normalized);
        }
    }

    private String buildNoteQuery(String keyword, String topic, String type) {
        Map<String, Object> bool = new LinkedHashMap<>();
        if (keyword != null) {
            bool.put("must", Map.of("multi_match", Map.of("query", keyword,
                    "fields", List.of("title^2", "topic"))));
        } else {
            bool.put("must", Map.of("match_all", Map.of()));
        }
        List<Object> filters = new ArrayList<>();
        if (topic != null) {
            filters.add(Map.of("match", Map.of("topic", topic)));
        }
        if (type != null && !type.isBlank() && !"note".equalsIgnoreCase(type)) {
            filters.add(Map.of("term", Map.of("type", Integer.parseInt(type.strip()))));
        }
        if (!filters.isEmpty()) {
            bool.put("filter", filters);
        }
        Map<String, Object> functionScore = Map.of(
                "query", Map.of("bool", bool),
                "functions", List.of(
                        fieldValueFactor("like_total", 0.5),
                        fieldValueFactor("collect_total", 0.3),
                        fieldValueFactor("comment_total", 0.2)),
                "score_mode", "sum",
                "boost_mode", "sum");
        return serialize(Map.of("function_score", functionScore));
    }

    private Map<String, Object> fieldValueFactor(String field, double factor) {
        return Map.of("field_value_factor", Map.of("field", field, "factor", factor,
                "modifier", "sqrt", "missing", 0));
    }

    private String buildUserQuery(String keyword) {
        return serialize(Map.of("match", Map.of("nickname", keyword)));
    }

    private String serialize(Map<String, Object> query) {
        try {
            return objectMapper.writeValueAsString(query);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize Elasticsearch search query", exception);
        }
    }

    private NoteSearchPage.Item toNoteItem(SearchHit<NoteSearchDocument> hit) {
        NoteSearchDocument note = hit.getContent();
        return new NoteSearchPage.Item(note.getNoteId(), note.getCover(), note.getTitle(), note.getTopic(),
                note.getCreatorNickname(), note.getCreatorAvatar(), note.getType(), note.getCreateTime(),
                note.getUpdateTime(), note.getLikeTotal(), note.getCollectTotal(), note.getCommentTotal(),
                hit.getScore());
    }

    private UserSearchPage.Item toUserItem(SearchHit<UserSearchDocument> hit) {
        UserSearchDocument user = hit.getContent();
        return new UserSearchPage.Item(user.getUserId(), user.getNickname(), user.getAvatar(), user.getXiaohashuId(),
                user.getNoteTotal(), user.getFansTotal(), hit.getScore());
    }

    private long parseId(String id) {
        String numericId = id.startsWith("note:") || id.startsWith("user:") ? id.substring(id.indexOf(':') + 1) : id;
        return Long.parseLong(numericId);
    }

    private void validatePage(int page, int size) {
        if (page < 1) throw new IllegalArgumentException("page must be greater than or equal to 1");
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private void reconcileUserNoteTotal(Long userId) {
        if (userId == null) return;
        userRepository.findById(Long.toString(userId)).ifPresent(user -> {
            long total = noteRepository.countByCreatorId(userId);
            user.setNoteTotal((int) Math.min(Integer.MAX_VALUE, total));
            userRepository.save(user);
        });
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
