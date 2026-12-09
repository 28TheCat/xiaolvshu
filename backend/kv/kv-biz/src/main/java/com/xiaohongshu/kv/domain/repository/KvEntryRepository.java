package com.xiaohongshu.kv.domain.repository;

import org.springframework.data.cassandra.repository.CassandraRepository;

import com.xiaohongshu.kv.domain.model.KvEntry;

public interface KvEntryRepository extends CassandraRepository<KvEntry, String> {
}
