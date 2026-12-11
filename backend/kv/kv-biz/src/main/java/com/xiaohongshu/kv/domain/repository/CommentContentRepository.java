package com.xiaohongshu.kv.domain.repository;

import com.xiaohongshu.kv.domain.dataobject.CommentContentDO;
import com.xiaohongshu.kv.domain.dataobject.CommentContentKey;
import org.springframework.data.cassandra.repository.CassandraRepository;

import java.util.List;
import java.util.UUID;

public interface CommentContentRepository extends CassandraRepository<CommentContentDO, CommentContentKey> {

    List<CommentContentDO> findByKeyNoteIdAndKeyYearMonthInAndKeyContentIdIn(
            Long noteId, List<String> yearMonths, List<UUID> contentIds);

    void deleteByKeyNoteIdAndKeyYearMonthAndKeyContentId(Long noteId, String yearMonth, UUID contentId);
}
