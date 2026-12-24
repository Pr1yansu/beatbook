package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** A rep's day: the route, visits and orders. */
class FieldWorkTest extends ApiTest {

    private UUID org;
    private String rep;
    private UUID repId;
    private String shop;
    private UUID oil;

    @BeforeEach
    void addRepShopAndProduct() {
        org = createOrganization("Pune West Distributors");
        rep = tokenFor(org, "REP");
        repId = UUID.fromString(read(get("/me", rep), "$.id"));
        shop = addShop("Sharma Kirana");
        oil = addProduct(org, "Sunflower oil", 14250);
    }

    @Test
    void routeFollowsTheOrderSetForTodayAndShowsWhatIsDone() {
        String second = addShop("Om Sai Traders");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        addStop(second, today, 2);
        addStop(shop, today, 1);
        addStop(addShop("Tomorrow's shop"), today.plusDays(1), 1);
        saveVisit(UUID.randomUUID(), rep, shop, "CLOSED");

        MvcTestResult route = get("/route/today", rep);
        assertThat(route).hasStatusOk();
        assertThat(route).bodyJson().extractingPath("$[*].customer.name").asArray()
                .containsExactly("Sharma Kirana", "Om Sai Traders");
        assertThat(route).bodyJson().extractingPath("$[*].outcome").asArray().containsExactly("CLOSED", null);
    }

    @Test
    void yesterdaysVisitDoesNotCountToday() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        addStop(shop, today, 1);
        visitAt(UUID.randomUUID(), Instant.now().minus(Duration.ofDays(1)));

        assertThat(get("/route/today", rep)).bodyJson().extractingPath("$[0].outcome").isNull();
    }

    @Test
    void savingTheSameVisitAgainKeepsTheFirst() {
        UUID id = UUID.randomUUID();
        assertThat(saveVisit(id, rep, shop, "CLOSED")).hasStatusOk();

        assertThat(saveVisit(id, rep, shop, "NO_NEED")).hasStatusOk()
                .bodyJson().extractingPath("$.outcome").isEqualTo("CLOSED");
        assertThat(get("/visits?customerId=" + shop, rep)).bodyJson().extractingPath("$.length()").isEqualTo(1);
    }

    @Test
    void aFastPhoneClockCannotPutAVisitInTheFuture() {
        MvcTestResult result = visitAt(UUID.randomUUID(), Instant.now().plus(Duration.ofDays(3)));

        assertThat(Instant.parse(read(result, "$.checkedInAt"))).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void halfALocationIsRefused() {
        assertThat(put("/visits/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "checkedInAt": "%s", "outcome": "CLOSED", "latitude": 18.5}"""
                .formatted(shop, Instant.now()))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void theServerPricesTheOrder() {
        UUID visit = UUID.randomUUID();
        saveVisit(visit, rep, shop, "ORDERED");

        MvcTestResult result = put("/orders/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "visitId": "%s", "placedAt": "%s",
                 "lines": [{"productId": "%s", "quantity": 12, "pricePaise": 1}]}"""
                .formatted(shop, visit, Instant.now(), oil));

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.totalPaise").isEqualTo(171000);
        assertThat(get("/orders/today", rep)).bodyJson().extractingPath("$[0].totalPaise").isEqualTo(171000);
        assertThat(get("/orders?customerId=" + shop, rep)).bodyJson()
                .extractingPath("$[0].lines[0].productName").isEqualTo("Sunflower oil 1 L");
    }

    @Test
    void aRepeatedOrderKeepsItsFirstPrice() {
        UUID id = UUID.randomUUID();
        placeOrder(id, rep, shop, oil);
        asOwner().sql("update product set price_paise = 99900 where id = ?").param(oil).update();

        assertThat(placeOrder(id, rep, shop, oil)).hasStatusOk()
                .bodyJson().extractingPath("$.totalPaise").isEqualTo(28500);
        assertThat(get("/orders/today", rep)).bodyJson().extractingPath("$.length()").isEqualTo(1);
    }

    /** A phone with bad signal may send the order again before the first try has finished. */
    @Test
    void tenCopiesSentAtOnceMakeOneOrder() throws Exception {
        UUID id = UUID.randomUUID();
        Callable<MvcTestResult> send = () -> placeOrder(id, rep, shop, oil);

        try (var phones = Executors.newFixedThreadPool(10)) {
            List<Future<MvcTestResult>> replies = phones.invokeAll(Collections.nCopies(10, send));
            for (Future<MvcTestResult> reply : replies) {
                assertThat(reply.get()).hasStatusOk();
            }
        }

        assertThat(asOwner().sql("select count(*) from order_line where order_id = ?").param(id)
                .query(Long.class).single()).isOne();
    }

    @Test
    void aDiscontinuedOrRepeatedProductIsRefused() {
        String twice = """
                {"customerId": "%s", "placedAt": "%s",
                 "lines": [{"productId": "%s", "quantity": 1}, {"productId": "%s", "quantity": 2}]}"""
                .formatted(shop, Instant.now(), oil, oil);
        assertThat(put("/orders/" + UUID.randomUUID(), rep, twice)).hasStatus(HttpStatus.CONFLICT);

        asOwner().sql("update product set active = false where id = ?").param(oil).update();
        assertThat(get("/products", rep)).bodyJson().extractingPath("$.length()").isEqualTo(0);
        assertThat(placeOrder(UUID.randomUUID(), rep, shop, oil)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void anOrderCannotUseSomeoneElsesVisit() {
        UUID visit = UUID.randomUUID();
        saveVisit(visit, tokenFor(org, "REP"), shop, "ORDERED");

        assertThat(put("/orders/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "visitId": "%s", "placedAt": "%s", "lines": [{"productId": "%s", "quantity": 1}]}"""
                .formatted(shop, visit, Instant.now(), oil))).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void otherOrganizationsAreShutOut() {
        UUID other = createOrganization("Nashik Traders");
        String outsider = tokenFor(other, "REP");
        UUID theirOil = addProduct(other, "Groundnut oil", 21000);
        saveVisit(UUID.randomUUID(), rep, shop, "CLOSED");

        assertThat(get("/visits?customerId=" + shop, outsider)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(get("/orders?customerId=" + shop, outsider)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(saveVisit(UUID.randomUUID(), outsider, shop, "CLOSED")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(placeOrder(UUID.randomUUID(), outsider, shop, theirOil)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(placeOrder(UUID.randomUUID(), rep, shop, theirOil)).hasStatus(HttpStatus.CONFLICT);
        assertThat(get("/products", outsider)).bodyJson().extractingPath("$[*].name").asArray()
                .containsExactly("Groundnut oil");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "MANAGER", "OFFICE"})
    void onlyRepsDoFieldWork(String role) {
        String token = tokenFor(org, role);

        assertThat(get("/route/today", token)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(saveVisit(UUID.randomUUID(), token, shop, "CLOSED")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(placeOrder(UUID.randomUUID(), token, shop, oil)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(get("/orders?customerId=" + shop, token)).hasStatusOk();
    }

    private String addShop(String name) {
        return read(post("/customers", rep, """
                {"name": "%s"}""".formatted(name)), "$.id");
    }

    private UUID addProduct(UUID orgId, String name, long pricePaise) {
        UUID id = UUID.randomUUID();
        asOwner().sql("""
                        insert into product (id, org_id, name, pack, category, price_paise, stock)
                        values (?, ?, ?, '1 L', 'OIL', ?, 1000)""")
                .params(id, orgId, name, pricePaise).update();
        return id;
    }

    private void addStop(String customer, LocalDate day, int position) {
        asOwner().sql("""
                        insert into route_stop (id, org_id, rep_id, customer_id, weekday, position)
                        values (?, ?, ?, ?, ?, ?)""")
                .params(UUID.randomUUID(), org, repId, UUID.fromString(customer), day.getDayOfWeek().getValue(),
                        position)
                .update();
    }

    private MvcTestResult saveVisit(UUID id, String token, String customer, String outcome) {
        return put("/visits/" + id, token, """
                {"customerId": "%s", "checkedInAt": "%s", "outcome": "%s", "latitude": 18.5074, "longitude": 73.8077}"""
                .formatted(customer, Instant.now(), outcome));
    }

    private MvcTestResult visitAt(UUID id, Instant checkedInAt) {
        return put("/visits/" + id, rep, """
                {"customerId": "%s", "checkedInAt": "%s", "outcome": "CLOSED"}""".formatted(shop, checkedInAt));
    }

    private MvcTestResult placeOrder(UUID id, String token, String customer, UUID product) {
        return put("/orders/" + id, token, """
                {"customerId": "%s", "placedAt": "%s", "lines": [{"productId": "%s", "quantity": 2}]}"""
                .formatted(customer, Instant.now(), product));
    }
}
