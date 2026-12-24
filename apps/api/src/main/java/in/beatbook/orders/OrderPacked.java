package in.beatbook.orders;

import java.util.UUID;

/** Published in the transaction that marks the order packed. */
public record OrderPacked(UUID orderId, UUID customerId, UUID repId, long totalPaise) {
}
