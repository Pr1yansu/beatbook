package in.beatbook.sync;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.TenantId;

/** Two people gave one field different values, and a manager has to pick. */
@Entity
@Table(name = "sync_conflict")
class Conflict {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private String recordType;
    private UUID recordId;
    private String field;
    private UUID repId;
    private String repValue;
    private Instant createdAt;
    private Instant resolvedAt;
    private UUID resolvedBy;
    private Boolean keptRep;

    protected Conflict() {
    }

    Conflict(String recordType, UUID recordId, String field, UUID repId, String repValue, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.recordType = recordType;
        this.recordId = recordId;
        this.field = field;
        this.repId = repId;
        this.repValue = repValue;
        this.createdAt = createdAt;
    }

    void changeRepValue(String value) {
        repValue = value;
    }

    void resolve(boolean keepRep, UUID managerId, Instant now) {
        keptRep = keepRep;
        resolvedBy = managerId;
        resolvedAt = now;
    }

    boolean isOpen() {
        return resolvedAt == null;
    }

    UUID getId() {
        return id;
    }

    String getRecordType() {
        return recordType;
    }

    UUID getRecordId() {
        return recordId;
    }

    String getField() {
        return field;
    }

    UUID getRepId() {
        return repId;
    }

    String getRepValue() {
        return repValue;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
