package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Who hears about what. */
class NotificationsTest extends ApiTest {

    private UUID org;
    private String rep;
    private String office;
    private String manager;
    private String shop;
    private UUID oil;

    @BeforeEach
    void addPeopleShopAndProduct() {
        org = createOrganization("Pune West Distributors");
        rep = tokenFor(org, "REP");
        office = tokenFor(org, "OFFICE");
        manager = tokenFor(org, "MANAGER");
        shop = read(post("/customers", office, """
                {"name": "Sharma Kirana", "area": "Kothrud"}"""), "$.id");
        oil = UUID.randomUUID();
        asOwner().sql("""
                        insert into product (id, org_id, name, pack, category, price_paise, stock)
                        values (?, ?, 'Sunflower oil', '1 L', 'OIL', 14250, 5)""")
                .params(oil, org).update();
    }

    @Test
    void theOfficeHearsAboutAnOrderOnceAndTheRepAboutItsProgress() {
        UUID order = UUID.randomUUID();
        placeOrder(order, 2);
        placeOrder(order, 2);

        assertThat(titles(office)).containsExactly("New order from Sharma Kirana");
        assertThat(titles(manager)).isEmpty();
        assertThat(titles(rep)).isEmpty();

        move(order, "CONFIRMED");
        move(order, "CONFIRMED");
        clock.advance(Duration.ofMinutes(1));
        move(order, "PACKED");

        assertThat(titles(rep)).containsExactly("Sharma Kirana: order packed", "Sharma Kirana: order confirmed");
        assertThat(get("/notifications", rep)).bodyJson()
                .extractingPath("$.items[1].body").isEqualTo("The office confirmed the order for ₹285.");
    }

    @Test
    void aRefusedOrderTellsNobody() {
        assertThat(placeOrder(UUID.randomUUID(), 6)).hasStatus(HttpStatus.CONFLICT);

        assertThat(titles(office)).isEmpty();
    }

    @Test
    void aRepHearsAboutALeadTheyWereGivenButNotTheirOwn() {
        String repId = read(get("/me", rep), "$.id");
        post("/leads", rep, """
                {"name": "Green Basket", "valueRupees": 9000}""");
        post("/leads", manager, """
                {"name": "Hotel Swad", "valueRupees": 18500, "ownerId": "%s"}""".formatted(repId));

        assertThat(titles(rep)).containsExactly("New lead: Hotel Swad");
    }

    @Test
    void aConflictGoesToTheManagerAndTheAnswerBackToTheRep() {
        put("/customers/" + shop, office, """
                {"name": "Sharma Kirana", "area": "Baner", "version": 0}""");
        post("/sync/push", rep, """
                {"operations": [{"id": "%s", "type": "EDIT_CUSTOMER", "recordId": "%s",
                 "details": {"fields": {"area": {"from": "Kothrud", "to": "Karve Nagar"}}}}]}"""
                .formatted(UUID.randomUUID(), shop));
        assertThat(titles(manager)).containsExactly("Sharma Kirana needs your choice");

        String conflict = read(get("/conflicts", manager), "$[0].id");
        put("/conflicts/" + conflict + "/choice", manager, """
                {"keep": "REP"}""");
        assertThat(get("/notifications", rep)).bodyJson()
                .extractingPath("$.items[0].body").isEqualTo("Your version was kept.");
    }

    @Test
    void readingMarksOnlyWhatWasOnScreen() {
        placeOrder(UUID.randomUUID(), 1);
        String seen = read(get("/notifications", office), "$.items[0].createdAt");
        clock.advance(Duration.ofMinutes(1));
        placeOrder(UUID.randomUUID(), 1);

        assertThat(put("/notifications/read", office, """
                {"upTo": "%s"}""".formatted(seen))).hasStatus(HttpStatus.NO_CONTENT);

        MvcTestResult latest = get("/notifications", office);
        assertThat(latest).bodyJson().extractingPath("$.unread").isEqualTo(1);
        assertThat(latest).bodyJson().extractingPath("$.items[0].readAt").isNull();
        assertThat(latest).bodyJson().extractingPath("$.items[1].readAt").isNotNull();
    }

    @Test
    void phonesReceiveOnlyTheirOwn() {
        UUID order = UUID.randomUUID();
        placeOrder(order, 1);
        move(order, "CONFIRMED");

        String mine = "$.changes[?(@.type == 'NOTIFICATION')].record.title";
        assertThat(get("/sync/pull", rep)).bodyJson().extractingPath(mine).asArray()
                .containsExactly("Sharma Kirana: order confirmed");
        assertThat(get("/sync/pull", tokenFor(org, "REP"))).bodyJson().extractingPath(mine).asArray().isEmpty();
    }

    private List<String> titles(String token) {
        return JsonPath.read(body(get("/notifications", token)), "$.items[*].title");
    }

    private MvcTestResult placeOrder(UUID id, int quantity) {
        return put("/orders/" + id, rep, """
                {"customerId": "%s", "placedAt": "%s", "lines": [{"productId": "%s", "quantity": %d}]}"""
                .formatted(shop, Instant.now(), oil, quantity));
    }

    private void move(UUID order, String status) {
        assertThat(put("/orders/" + order + "/status", office, """
                {"status": "%s"}""".formatted(status))).hasStatusOk();
    }
}
