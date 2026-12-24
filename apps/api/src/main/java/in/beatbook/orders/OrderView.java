package in.beatbook.orders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record OrderView(UUID id, UUID customerId, UUID repId, Instant placedAt, OrderStatus status,
        long totalPaise, List<Line> lines) {

    static OrderView of(SalesOrder order) {
        List<Line> lines = order.getLines().stream()
                .map(line -> new Line(line.getProductId(), line.getProductName(), line.getPricePaise(),
                        line.getQuantity(), line.totalPaise()))
                .toList();
        return new OrderView(order.getId(), order.getCustomerId(), order.getRepId(), order.getPlacedAt(),
                order.getStatus(), order.getTotalPaise(), lines);
    }

    record Line(UUID productId, String productName, long pricePaise, int quantity, long totalPaise) {
    }
}
