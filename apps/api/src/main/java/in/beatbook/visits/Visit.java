package in.beatbook.visits;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;

import org.hibernate.annotations.TenantId;

import org.springframework.data.domain.Persistable;

@Entity
class Visit implements Persistable<UUID> {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID customerId;
    private UUID repId;

    /** When the phone says it happened, and when it reached us. */
    private Instant checkedInAt;
    private Instant receivedAt;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    private String note;
    private Double latitude;
    private Double longitude;
    private Double accuracyMetres;

    @Transient
    private boolean saved;

    protected Visit() {
    }

    Visit(UUID id, UUID repId, NewVisit details, Instant checkedInAt, Instant receivedAt) {
        this.id = id;
        this.repId = repId;
        this.customerId = details.customerId();
        this.checkedInAt = checkedInAt;
        this.receivedAt = receivedAt;
        this.outcome = details.outcome();
        this.note = details.note();
        this.latitude = details.latitude();
        this.longitude = details.longitude();
        this.accuracyMetres = details.accuracyMetres();
    }

    @PostLoad
    @PostPersist
    void markSaved() {
        saved = true;
    }

    /** The id is set before saving, so Spring Data cannot tell a new visit by a missing one. */
    @Override
    public boolean isNew() {
        return !saved;
    }

    @Override
    public UUID getId() {
        return id;
    }

    UUID getCustomerId() {
        return customerId;
    }

    UUID getRepId() {
        return repId;
    }

    Instant getCheckedInAt() {
        return checkedInAt;
    }

    Outcome getOutcome() {
        return outcome;
    }

    String getNote() {
        return note;
    }
}
