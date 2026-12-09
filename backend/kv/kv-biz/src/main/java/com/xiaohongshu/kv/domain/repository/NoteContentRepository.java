package com.xiaohongshu.kv.domain.repository;

import java.util.UUID;

import org.springframework.data.cassandra.repository.CassandraRepository;

import com.xiaohongshu.kv.domain.dataobject.NoteContentDO;

public interface NoteContentRepository extends CassandraRepository<NoteContentDO, UUID> {
}
