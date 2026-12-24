package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** What happens to orders once they reach the office: stock, progress, prices, routes and totals. */
class OfficeTest extends ApiTest {

    private UUID org;
    private String rep;
    private String repId;
    private String office;
    private String admin;
    private String manager;
    private String shop;
    private String oil;

    @BeforeEach
    void addPeopleShopAndProduct() {
        org = createOrganization("Pune West Distributors");
        rep = tokenFor(org, "REP");
        repId = read(get("/me", rep), "$.id");
        office = tokenFor(org, "OFFICE");
        admin = tokenFor(org, "ADMIN");
        manager = tokenFor(org, "MANAGER");
        shop = read(post("/customers", office, """
                {"name": "Sharma Kirana"}"""), "$.id");
        oil = addProduct("Sunflower oil", 9);
    }

    /** The last nine packs, wanted by thirty phones at once. */
    @Test
    void stockIsNeverOversold() throws Exception {
        List<Callable<MvcTestResult>> phones = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            phones.add(() -> order(UUID.randomUUID(), line(oil, 1)));
        }
        int sold = 0;
        try (var pool = Executors.newFixedThreadPool(10)) {
            for (Future<MvcTestResult> reply : pool.invokeAll(phones)) {
                sold += reply.get().getResponse().getStatus() == 200 ? 1 : 0;
            }
        }

        assertThat(sold).isEqualTo(9);
        assertThat(stockOf(oil)).isZero();
        assertThat(order(UUID.randomUUID(), line(oil, 1))).bodyJson()
                .extractingPath("$.detail").isEqualTo("Sunflower oil 1 L is out of stock");
    }

    @Test
    void aRefusedOrderTakesNothing() {
        String dal = addProduct("Toor dal", 2);

        MvcTestResult result = order(UUID.randomUUID(), line(oil, 5), line(dal, 3));

        assertThat(result).hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.detail").isEqualTo("Only 2 of Toor dal 1 L left");
        assertThat(stockOf(oil)).isEqualTo(9);
        assertThat(stockOf(dal)).isEqualTo(2);
    }

    @Test
    void repeatingAnOrderTakesStockOnce() {
        UUID id = UUID.randomUUID();
        order(id, line(oil, 4));
        order(id, line(oil, 4));

        assertThat(stockOf(oil)).isEqualTo(5);
    }

    @Test
    void ordersAreConfirmedThenPacked() {
        UUID id = UUID.randomUUID();
        order(id, line(oil, 1));

        assertThat(move(id, "PACKED", office)).hasStatus(HttpStatus.CONFLICT);
        assertThat(move(id, "CONFIRMED", rep)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(move(id, "CONFIRMED", office)).hasStatusOk();
        assertThat(move(id, "CONFIRMED", office)).hasStatusOk();
        assertThat(move(id, "PACKED", office)).hasStatusOk();
        assertThat(move(id, "NEW", office)).hasStatus(HttpStatus.CONFLICT);

        MvcTestResult latest = get("/orders/latest", office);
        assertThat(latest).bodyJson().extractingPath("$[0].status").isEqualTo("PACKED");
        assertThat(latest).bodyJson().extractingPath("$[0].customerName").isEqualTo("Sharma Kirana");
        assertThat(get("/orders/latest", rep)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void onlyAnAdminChangesPricesAndTheOfficeReceivesDeliveries() {
        String price = """
                {"pricePaise": 15000}""";
        assertThat(put("/products/" + oil + "/price", office, price)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(put("/products/" + oil + "/price", admin, price)).hasStatusOk()
                .bodyJson().extractingPath("$.pricePaise").isEqualTo(15000);

        assertThat(post("/products/" + oil + "/deliveries", office, """
                {"quantity": 11}""")).hasStatusOk().bodyJson().extractingPath("$.stock").isEqualTo(20);
        assertThat(post("/products/" + oil + "/deliveries", rep, """
                {"quantity": 11}""")).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void aManagerPlansTheRepsDay() {
        String second = read(post("/customers", office, """
                {"name": "Om Sai Traders"}"""), "$.id");
        int today = LocalDate.now(ZoneId.of("Asia/Kolkata")).getDayOfWeek().getValue();
        String path = "/reps/" + repId + "/route/" + today;

        assertThat(put(path, manager, plan(shop, second))).hasStatusOk();
        assertThat(put(path, manager, plan(second, shop))).hasStatusOk();
        assertThat(put(path, manager, plan(shop, shop))).hasStatus(HttpStatus.CONFLICT);
        assertThat(put(path, rep, plan(shop))).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(put("/reps/" + repId + "/route/8", manager, plan(shop))).hasStatus(HttpStatus.BAD_REQUEST);

        assertThat(get("/route/today", rep)).bodyJson().extractingPath("$[*].customer.name").asArray()
                .containsExactly("Om Sai Traders", "Sharma Kirana");
    }

    @Test
    void totalsAddUpAndStayInsideTheOrganization() {
        aManagerPlansTheRepsDay();
        put("/visits/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "checkedInAt": "%s", "outcome": "ORDERED", "latitude": 18.5, "longitude": 73.8}"""
                .formatted(shop, Instant.now()));
        order(UUID.randomUUID(), line(oil, 2));
        get("/sync/pull", rep);

        MvcTestResult today = get("/reports/today", manager);
        assertThat(today).bodyJson().extractingPath("$.reps[0].done").isEqualTo(1);
        assertThat(today).bodyJson().extractingPath("$.reps[0].planned").isEqualTo(2);
        assertThat(today).bodyJson().extractingPath("$.reps[0].orderedPaise").isEqualTo(28400);
        assertThat(today).bodyJson().extractingPath("$.reps[0].syncedAt").isNotNull();
        assertThat(today).bodyJson().extractingPath("$.visits[0].latitude").isEqualTo(18.5);

        MvcTestResult sales = get("/reports/sales?days=7", manager);
        assertThat(sales).bodyJson().extractingPath("$.days.length()").isEqualTo(7);
        assertThat(sales).bodyJson().extractingPath("$.days[6].totalPaise").isEqualTo(28400);
        assertThat(sales).bodyJson().extractingPath("$.products[0].name").isEqualTo("Sunflower oil 1 L");

        String outsider = tokenFor(createOrganization("Nashik Traders"), "MANAGER");
        assertThat(get("/reports/today", outsider)).bodyJson().extractingPath("$.reps").asArray().isEmpty();
        assertThat(get("/reports/sales?days=7", outsider)).bodyJson()
                .extractingPath("$.days[6].totalPaise").isEqualTo(0);
        assertThat(get("/reports/today", rep)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(get("/orders/latest", outsider)).bodyJson().extractingPath("$").asArray().isEmpty();
    }

    @Test
    void someoneSwitchedOffCannotSignIn() {
        String phone = createPerson(org, "REP");
        String id = read(login(phone, PIN), "$.user.id");

        assertThat(put("/people/" + id + "/active", admin, """
                {"active": false}""")).hasStatusOk();
        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(put("/people/" + read(get("/me", admin), "$.id") + "/active", admin, """
                {"active": false}""")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void onlyAdminsSeeChaosRuns() {
        asOwner().sql("""
                insert into chaos_run (ran_at, report) values (now(), '{"seed": 7, "passed": true}')""").update();

        assertThat(get("/chaos/runs", admin)).bodyJson().extractingPath("$[0].report.seed").isEqualTo(7);
        assertThat(get("/chaos/runs", manager)).hasStatus(HttpStatus.FORBIDDEN);
    }

    private String addProduct(String name, int stock) {
        return read(post("/products", admin, """
                {"name": "%s", "pack": "1 L", "category": "OIL", "pricePaise": 14200, "stock": %d}"""
                .formatted(name, stock)), "$.id");
    }

    private int stockOf(String product) {
        return asOwner().sql("select stock from product where id = ?").param(UUID.fromString(product))
                .query(Integer.class).single();
    }

    private static String line(String product, int quantity) {
        return """
                {"productId": "%s", "quantity": %d}""".formatted(product, quantity);
    }

    private MvcTestResult order(UUID id, String... lines) {
        return put("/orders/" + id, rep, """
                {"customerId": "%s", "placedAt": "%s", "lines": [%s]}"""
                .formatted(shop, Instant.now(), String.join(",", lines)));
    }

    private MvcTestResult move(UUID order, String status, String token) {
        return put("/orders/" + order + "/status", token, """
                {"status": "%s"}""".formatted(status));
    }

    private static String plan(String... customers) {
        return "{\"customerIds\": [\"%s\"]}".formatted(String.join("\",\"", customers));
    }
}
