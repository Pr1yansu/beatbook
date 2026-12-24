package in.beatbook.leads;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.TenantId;

/** One step in a lead's history. The first one has no {@code fromStage}. */
@Entity
@Table(name = "lead_stage_change")
class StageChange {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID leadId;

    @Enumerated(EnumType.STRING)
    private Stage fromStage;

    @Enumerated(EnumType.STRING)
    private Stage toStage;

    private UUID changedBy;
    private Instant changedAt;

    protected StageChange() {
    }

    StageChange(UUID leadId, Stage fromStage, Stage toStage, UUID changedBy, Instant changedAt) {
        this.id = UUID.randomUUID();
        this.leadId = leadId;
        this.fromStage = fromStage;
        this.toStage = toStage;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    Stage getFromStage() {
        return fromStage;
    }

    Stage getToStage() {
        return toStage;
    }

    UUID getChangedBy() {
        return changedBy;
    }

    Instant getChangedAt() {
        return changedAt;
    }
}
