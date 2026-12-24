package in.beatbook.orders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** The last three months for every shop, so a rep can see what was bought last time. */
@Component
class OrdersOnPhones implements SyncedRecords {

    private static final Duration HISTORY = Duration.ofDays(90);

    private final OrderRepository orders;
    private final Clock clock;

    OrdersOnPhones(OrderRepository orders, Clock clock) {
        this.orders = orders;
        this.clock = clock;
    }

    @Override
    public String type() {
        return "ORDER";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        Instant oldest = clock.instant().minus(HISTORY);
        return orders.findByIdInOrderByPlacedAtDesc(ids).stream()
                .filter(order -> order.getPlacedAt().isAfter(oldest))
                .collect(Collectors.toMap(SalesOrder::getId, OrderView::of));
    }
}
