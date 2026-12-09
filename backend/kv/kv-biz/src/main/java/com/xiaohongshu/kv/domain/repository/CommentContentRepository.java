package com.xiaohongshu.kv.domain.repository;

import com.xiaohongshu.kv.domain.dataobject.CommentContentDO;
import com.xiaohongshu.kv.domain.dataobject.CommentContentKey;
import org.springframework.data.cassandra.repository.CassandraRepository;

public interface CommentContentRepository extends CassandraRepository<CommentContentDO, CommentContentKey> {
}
