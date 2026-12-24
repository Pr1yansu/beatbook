package in.beatbook.chaos;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** An order as the phone remembers it. This is what the server's version is compared with in the end. */
record PhoneOrder(UUID operationId, UUID orderId, UUID customerId, Instant placedAt, Map<UUID, Integer> lines) {

    /** The operation, in the form the sync endpoint expects. */
    Map<String, Object> toOperation() {
        return Map.of(
                "id", operationId,
                "type", "PLACE_ORDER",
                "recordId", orderId,
                "details", Map.of(
                        "customerId", customerId,
                        "placedAt", placedAt.toString(),
                        "lines", lines.entrySet().stream()
                                .map(line -> Map.of("productId", line.getKey(), "quantity", line.getValue()))
                                .toList()));
    }
}
