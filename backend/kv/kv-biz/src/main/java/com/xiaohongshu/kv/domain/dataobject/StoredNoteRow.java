package com.xiaohongshu.kv.domain.dataobject;

import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("stored_note")
public record StoredNoteRow(
        @PrimaryKey StoredNoteKey key,
        String content) {}
