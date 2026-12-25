package in.beatbook.notifications;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

import org.hibernate.annotations.TenantId;

@Entity
class Notification {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID personId;

    @Enumerated(EnumType.STRING)
    private Kind kind;

    private String title;
    private String body;
    private UUID recordId;
    private boolean onPhone;
    private Instant createdAt;
    private Instant readAt;

    protected Notification() {
    }

    Notification(UUID personId, boolean onPhone, Kind kind, String title, String body, UUID recordId, Instant now) {
        this.id = UUID.randomUUID();
        this.personId = personId;
        this.onPhone = onPhone;
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.recordId = recordId;
        this.createdAt = now;
    }

    UUID getId() {
        return id;
    }

    UUID getPersonId() {
        return personId;
    }

    Kind getKind() {
        return kind;
    }

    String getTitle() {
        return title;
    }

    String getBody() {
        return body;
    }

    UUID getRecordId() {
        return recordId;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getReadAt() {
        return readAt;
    }

    /** Tells the apps where to go. {@code recordId} is a customer for orders and messages, a lead for leads. */
    enum Kind {
        ORDER_PLACED,
        ORDER_CONFIRMED,
        ORDER_PACKED,
        SHOP_REPLIED,
        LEAD_GIVEN,
        LEAD_WON,
        CONFLICT_RAISED,
        CONFLICT_SETTLED,
        COMPANY_ASKED
    }
}
