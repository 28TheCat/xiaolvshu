package com.xiaohongshu.kv.domain.dataobject;

import java.util.UUID;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("stored_note")
public record StoredNoteRow(
        @PrimaryKeyColumn(name = "owner_id", ordinal = 0, type = PrimaryKeyType.PARTITIONED) long ownerId,
        @PrimaryKeyColumn(name = "id", ordinal = 1, type = PrimaryKeyType.PARTITIONED) UUID id,
        String content) {}
