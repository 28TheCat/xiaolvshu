package com.xiaohongshu.kv.domain.dataobject;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;

/** Composite partition key for stored_note. */
@PrimaryKeyClass
public class StoredNoteKey implements Serializable {
    private static final long serialVersionUID = 1L;

    @PrimaryKeyColumn(name = "owner_id", ordinal = 0, type = PrimaryKeyType.PARTITIONED)
    private Long ownerId;

    @PrimaryKeyColumn(name = "id", ordinal = 1, type = PrimaryKeyType.PARTITIONED)
    private UUID id;

    public StoredNoteKey() {
    }

    public StoredNoteKey(Long ownerId, UUID id) {
        this.ownerId = ownerId;
        this.id = id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StoredNoteKey that)) {
            return false;
        }
        return Objects.equals(ownerId, that.ownerId) && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ownerId, id);
    }
}
