package com.xiaohongshu.note.feed;

import com.xiaohongshu.storage.dto.CoverThumbnail;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
class CoverThumbnailIndex {
    private static final String INDEX_KEY = "note:cover-thumbnail:v1";
    private final HashOperations<String, String, String> ready;
    private final String publicBase;

    CoverThumbnailIndex(StringRedisTemplate redis, @Value("${note.cover-thumbnail.public-base:}") String publicBase) {
        this.ready = redis.opsForHash();
        this.publicBase = publicBase.strip().replaceFirst("/+$", "");
    }

    void markReady(String id) {
        ready.put(INDEX_KEY, id, "1");
    }

    Map<String, String> findReady(List<String> sources) {
        var idsBySource = new HashMap<String, String>();
        sources.stream().filter(Objects::nonNull).distinct().forEach(source -> {
            var cover = CoverThumbnail.from(source);
            if (cover != null) idsBySource.put(source, cover.id());
        });
        if (idsBySource.isEmpty()) return Map.of();

        var ids = new ArrayList<>(idsBySource.values());
        List<String> matches = ready.multiGet(INDEX_KEY, ids);
        if (matches == null) return Map.of();

        var paths = new HashMap<String, String>();
        for (int index = 0; index < ids.size(); index++) {
            if (matches.get(index) != null) {
                String id = ids.get(index);
                paths.put(id, publicBase + CoverThumbnail.path(id));
            }
        }
        idsBySource.replaceAll((source, id) -> paths.get(id));
        idsBySource.values().removeIf(Objects::isNull);
        return idsBySource;
    }
}
