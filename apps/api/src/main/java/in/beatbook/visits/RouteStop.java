package in.beatbook.visits;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import org.hibernate.annotations.TenantId;

/** One shop on a rep's round for one day of the week. */
@Entity
class RouteStop {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID repId;
    private UUID customerId;
    private short weekday;
    private short position;

    protected RouteStop() {
    }

    RouteStop(UUID repId, UUID customerId, int weekday, int position) {
        this.id = UUID.randomUUID();
        this.repId = repId;
        this.customerId = customerId;
        this.weekday = (short) weekday;
        this.position = (short) position;
    }

    UUID getId() {
        return id;
    }

    UUID getRepId() {
        return repId;
    }

    UUID getCustomerId() {
        return customerId;
    }

    short getWeekday() {
        return weekday;
    }

    short getPosition() {
        return position;
    }
}
