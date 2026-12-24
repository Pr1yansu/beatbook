package in.beatbook.leads;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import org.hibernate.annotations.TenantId;

@Entity
class Lead {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private String name;
    private String phone;
    private long valueRupees;
    private String note;
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    private Stage stage;

    private Instant stageChangedAt;
    private Instant createdAt;

    @Version
    private Long version;

    protected Lead() {
    }

    Lead(UUID id, LeadDetails details, UUID ownerId, Instant now) {
        this.id = id;
        this.stage = Stage.NEW;
        this.stageChangedAt = now;
        this.createdAt = now;
        update(details, ownerId);
    }

    final void update(LeadDetails details, UUID ownerId) {
        this.name = details.name();
        this.phone = details.phone();
        this.valueRupees = details.valueRupees();
        this.note = details.note();
        this.ownerId = ownerId;
    }

    void moveTo(Stage next, Instant now) {
        stage = next;
        stageChangedAt = now;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    String getPhone() {
        return phone;
    }

    long getValueRupees() {
        return valueRupees;
    }

    String getNote() {
        return note;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    Stage getStage() {
        return stage;
    }

    Instant getStageChangedAt() {
        return stageChangedAt;
    }

    Long getVersion() {
        return version;
    }
}
