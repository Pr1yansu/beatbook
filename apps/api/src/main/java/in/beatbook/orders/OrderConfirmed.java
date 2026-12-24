package in.beatbook.orders;

import java.util.UUID;

/** Published in the transaction that confirms the order. */
public record OrderConfirmed(UUID orderId, UUID customerId, UUID repId, long totalPaise) {
}
