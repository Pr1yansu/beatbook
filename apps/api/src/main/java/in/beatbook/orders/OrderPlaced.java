package in.beatbook.orders;

import java.util.UUID;

/** Published once for each order, however often the phone sends it. */
public record OrderPlaced(UUID orderId, UUID customerId, UUID repId, long totalPaise) {
}
