package in.beatbook.orders;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.TenantId;

import org.springframework.data.domain.Persistable;

/** The database only lets the status change, so updates must leave the other columns out. */
@Entity
@DynamicUpdate
class SalesOrder implements Persistable<UUID> {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID customerId;
    private UUID repId;
    private UUID visitId;
    private Instant placedAt;
    private Instant receivedAt;
    private long totalPaise;

    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.NEW;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    @OrderBy("position")
    private List<OrderLine> lines = new ArrayList<>();

    @Transient
    private boolean saved;

    protected SalesOrder() {
    }

    SalesOrder(UUID id, UUID customerId, UUID repId, UUID visitId, List<OrderLine> lines, Instant placedAt,
            Instant receivedAt) {
        this.id = id;
        this.customerId = customerId;
        this.repId = repId;
        this.visitId = visitId;
        this.placedAt = placedAt;
        this.receivedAt = receivedAt;
        this.lines.addAll(lines);
        this.totalPaise = lines.stream().mapToLong(OrderLine::totalPaise).sum();
    }

    void moveTo(OrderStatus next) {
        status = next;
    }

    @PostLoad
    @PostPersist
    void markSaved() {
        saved = true;
    }

    /** The id is set before saving, so Spring Data cannot tell a new order by a missing one. */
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

    Instant getPlacedAt() {
        return placedAt;
    }

    Instant getReceivedAt() {
        return receivedAt;
    }

    OrderStatus getStatus() {
        return status;
    }

    long getTotalPaise() {
        return totalPaise;
    }

    List<OrderLine> getLines() {
        return lines;
    }
}
