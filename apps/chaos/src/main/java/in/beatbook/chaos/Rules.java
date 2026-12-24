package in.beatbook.chaos;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Compares what the phones remember with what is in the database. Neither side is asked to judge itself. */
class Rules {

    private final ThrowawayDatabase database;
    private final World world;
    private final Journal journal;

    Rules(ThrowawayDatabase database, World world, Journal journal) {
        this.database = database;
        this.world = world;
        this.journal = journal;
    }

    Result check() throws SQLException {
        Map<UUID, Map<UUID, Integer>> saved = new HashMap<>();
        Map<UUID, Integer> stockLeft = new HashMap<>();
        long rows;
        try (Connection connection = database.connect(); var statement = connection.createStatement()) {
            var lines = statement.executeQuery("select order_id, product_id, quantity from order_line");
            while (lines.next()) {
                saved.computeIfAbsent(lines.getObject(1, UUID.class), id -> new HashMap<>())
                        .merge(lines.getObject(2, UUID.class), lines.getInt(3), Integer::sum);
            }
            var products = statement.executeQuery("select id, stock from product");
            while (products.next()) {
                stockLeft.put(products.getObject(1, UUID.class), products.getInt(2));
            }
            var orders = statement.executeQuery("select count(*) from sales_order");
            orders.next();
            rows = orders.getLong(1);
        }
        return compare(saved, rows, stockLeft);
    }

    Result compare(Map<UUID, Map<UUID, Integer>> saved, long savedRows, Map<UUID, Integer> stockLeft) {
        List<String> problems = new ArrayList<>();
        int applied = 0;
        int outOfStock = 0;
        int lost = 0;
        int doubled = 0;

        for (PhoneOrder order : journal.orders()) {
            Answer answer = journal.answerFor(order);
            Map<UUID, Integer> onServer = saved.get(order.orderId());
            if (answer != null && answer.isOutOfStock() && onServer == null) {
                outOfStock++;
            } else if (answer != null && answer.isApplied() && order.lines().equals(onServer)) {
                applied++;
            } else if (onServer != null && timesSaved(order.lines(), onServer) > 1) {
                doubled++;
                problems.add("Order %s was saved more than once".formatted(order.orderId()));
            } else {
                lost++;
                problems.add("Order %s: the phone heard %s, but the server has %s"
                        .formatted(order.orderId(), answer, onServer == null ? "nothing" : onServer));
            }
        }
        if (savedRows > applied + lost + doubled) {
            doubled += (int) (savedRows - applied - lost - doubled);
            problems.add("The server has %d orders, but phones made only %d".formatted(savedRows, journal.orders().size()));
        }

        int oversold = 0;
        for (UUID product : world.startingStock().keySet()) {
            int start = world.startingStock().get(product);
            int sold = saved.values().stream().mapToInt(lines -> lines.getOrDefault(product, 0)).sum();
            oversold += Math.max(0, sold - start);
            if (start - sold != stockLeft.get(product)) {
                problems.add("Product %s: %d in stock at first, %d sold, yet %d left"
                        .formatted(product, start, sold, stockLeft.get(product)));
            }
        }
        if (oversold > 0) {
            problems.add("%d more packs were sold than there were".formatted(oversold));
        }
        return new Result(applied, outOfStock, lost, doubled, oversold, problems);
    }

    private static int timesSaved(Map<UUID, Integer> ordered, Map<UUID, Integer> onServer) {
        UUID product = ordered.keySet().iterator().next();
        return onServer.getOrDefault(product, 0) / ordered.get(product);
    }

    /** {@code outOfStock} orders are not lost: the rep was told, and nothing was saved. */
    record Result(int saved, int outOfStock, int lost, int doubled, int oversold, List<String> problems) {

        boolean passed() {
            return problems.isEmpty();
        }
    }
}
