package in.beatbook.chaos;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One distributor with a rep for every phone, some shops, and products of which a few are nearly sold out. */
record World(List<String> repPhones, List<UUID> shops, Map<UUID, Integer> startingStock, UUID scarceProduct) {

    static final String PIN = "1234";

    private static final int SHOPS = 100;
    private static final int PRODUCTS = 200;
    private static final int PLENTY = 1_000_000;
    private static final int SCARCE = 9;

    static World create(ThrowawayDatabase database, Settings settings) throws SQLException {
        UUID org = UUID.randomUUID();
        List<String> reps = new ArrayList<>();
        List<UUID> shops = new ArrayList<>();
        Map<UUID, Integer> stock = new LinkedHashMap<>();

        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            connection.createStatement().execute("create extension if not exists pgcrypto");
            run(connection, "insert into organization (id, name) values (?, 'Chaos lab')", org);
            for (int i = 0; i < settings.phones(); i++) {
                String phone = "9%09d".formatted(i);
                // Cheap hashes, so that signing in hundreds of phones does not take minutes.
                run(connection, """
                        insert into app_user (id, org_id, name, phone, role, pin_hash)
                        values (?, ?, ?, ?, 'REP', crypt(?, gen_salt('bf', 4)))""",
                        UUID.randomUUID(), org, "Phone " + (i + 1), phone, PIN);
                reps.add(phone);
            }
            for (int i = 0; i < SHOPS; i++) {
                UUID id = UUID.randomUUID();
                run(connection, "insert into customer (id, org_id, name) values (?, ?, ?)", id, org, "Shop " + (i + 1));
                shops.add(id);
            }
            for (int i = 0; i < PRODUCTS; i++) {
                UUID id = UUID.randomUUID();
                int amount = i == 0 ? SCARCE : PLENTY;
                run(connection, """
                        insert into product (id, org_id, name, pack, category, price_paise, stock)
                        values (?, ?, ?, '1 L', 'OIL', ?, ?)""", id, org, "Product " + (i + 1), 1000 + i, amount);
                stock.put(id, amount);
            }
            connection.commit();
        }
        return new World(reps, shops, stock, stock.keySet().iterator().next());
    }

    List<Phone> phones(Settings settings, Journal journal) {
        List<Phone> phones = new ArrayList<>();
        for (int i = 0; i < settings.phones(); i++) {
            int orders = settings.orders() / settings.phones() + (i < settings.orders() % settings.phones() ? 1 : 0);
            phones.add(new Phone(i + 1, repPhones.get(i), orders, this, settings, journal));
        }
        return phones;
    }

    private static void run(Connection connection, String sql, Object... values) throws SQLException {
        try (var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.execute();
        }
    }
}
