package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import in.beatbook.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The one page that looks across companies: only for whoever runs Beatbook, and only totals. */
class PlatformTest extends ApiTest {

    private UUID pune;
    private UUID nashik;
    private String ownerPhone;
    private String owner;

    @BeforeEach
    void twoCompaniesAndSomeoneWhoRunsBeatbook() {
        pune = createOrganization("Pune " + UUID.randomUUID());
        nashik = createOrganization("Nashik " + UUID.randomUUID());
        UUID beatbook = createOrganization("Beatbook " + UUID.randomUUID());
        ownerPhone = createPerson(beatbook, "ADMIN");
        asOwner().sql("insert into platform_owner (phone, added) values (?, 'SETTING')").param(ownerPhone).update();
        owner = read(login(ownerPhone, PIN), "$.accessToken");
    }

    @AfterEach
    void nobodyRunsIt() {
        asOwner().sql("delete from platform_owner").update();
    }

    @Test
    void ownerSeesTheTotalsOfEveryCompany() {
        order(pune, 14_200, 3);
        order(pune, 14_200, 2);
        order(nashik, 21_000, 1);

        MvcTestResult report = get("/platform/report?days=7", owner);

        assertThat(report).hasStatusOk();
        assertThat(company(report, pune)).containsEntry("orders", 2).containsEntry("salesPaise", 71_000)
                .containsEntry("shops", 2).containsEntry("working", 2).containsEntry("people", 6);
        assertThat(company(report, nashik)).containsEntry("orders", 1).containsEntry("salesPaise", 21_000);
        assertThat((List<?>) JsonPath.read(body(report), "$.days")).hasSize(7);
        assertThat((int) JsonPath.read(body(report), "$.days[6].salesPaise")).isGreaterThanOrEqualTo(92_000);
    }

    /** Whoever runs Beatbook has no business knowing which shops a company sells to. */
    @Test
    void reportNamesNoShopAndNobody() {
        order(pune, 14_200, 3);

        assertThat(body(get("/platform/report", owner)))
                .doesNotContain("Sharma Kirana", "Sunflower", "REP 98", "OFFICE 98", ownerPhone);
    }

    @Test
    void comparesWithThePeriodBefore() {
        int before = JsonPath.read(body(get("/platform/report?days=7", owner)), "$.previous.orders");
        order(pune, 14_200, 1);
        clock.advance(Duration.ofDays(7));

        MvcTestResult report = get("/platform/report?days=7", read(login(ownerPhone, PIN), "$.accessToken"));

        assertThat((int) JsonPath.read(body(report), "$.previous.orders")).isGreaterThan(before);
        assertThat(company(report, pune)).containsEntry("orders", 0).containsEntry("working", 0);
    }

    @Test
    void adminOfACompanyIsRefused() {
        for (String role : List.of("ADMIN", "MANAGER", "OFFICE", "REP")) {
            assertThat(get("/platform/report", tokenFor(pune, role))).hasStatus(HttpStatus.FORBIDDEN);
        }
    }

    /** The PIN of the demo's owner is public. */
    @Test
    void theDemosOwnerSeesNothingOfARealCompany() {
        order(pune, 14_200, 1);
        order(nashik, 21_000, 1);
        asOwner().sql("update platform_owner set added = 'DEMO'").update();
        asOwner().sql("update organization set shared = true where name like 'Beatbook %' or id = ?").param(pune).update();

        MvcTestResult report = get("/platform/report?days=7", owner);

        assertThat(company(report, pune)).containsEntry("orders", 1);
        assertThat(body(report)).doesNotContain("Nashik");
        assertThat((int) JsonPath.read(body(report), "$.days[6].salesPaise")).isEqualTo(14_200);
        assertThat((int) JsonPath.read(body(report), "$.days[6].visits")).isEqualTo(1);
    }

    @Test
    void ownerWhoWasSwitchedOffIsRefused() {
        asOwner().sql("update app_user set active = false where phone = ?").param(ownerPhone).update();

        assertThat(get("/platform/report", owner)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void onlyTheOwnerIsToldThatTheyAre() {
        assertThat(get("/me", owner)).bodyJson().extractingPath("$.platformOwner").isEqualTo(true);
        assertThat(login(ownerPhone, PIN)).bodyJson().extractingPath("$.user.platformOwner").isEqualTo(true);
        assertThat(get("/me", tokenFor(pune, "ADMIN"))).bodyJson().extractingPath("$.platformOwner").isEqualTo(false);
    }

    /** Even with a mistake in the application, Postgres would not hand these out. */
    @Test
    void databaseAnswersNobodyElse() {
        order(pune, 14_200, 1);
        String admin = read(login(createPerson(pune, "ADMIN"), PIN), "$.user.id");

        for (String question : List.of("platform_days", "platform_companies", "platform_health")) {
            assertThat(asApp().sql("select count(*) from " + question + "(cast(? as uuid), current_date - 7, current_date)")
                    .param(admin).query(Long.class).single()).as(question).isZero();
        }
        try (var ignored = TenantContext.enter(pune)) {
            assertThatThrownBy(() -> asApp().sql("insert into platform_owner values ('9800000001', 'SETTING')").update())
                    .hasMessageContaining("permission denied");
            assertThatThrownBy(() -> asApp().sql("select count(*) from platform_owner").query(Long.class).single())
                    .hasMessageContaining("permission denied");
        }
    }

    private JdbcClient asApp() {
        return JdbcClient.create(appConnection);
    }

    /** A rep visits a new shop and sells one product there. */
    private void order(UUID company, int price, int quantity) {
        String office = tokenFor(company, "OFFICE");
        String rep = tokenFor(company, "REP");
        String shop = read(post("/customers", office, """
                {"name": "Sharma Kirana"}"""), "$.id");
        String oil = read(post("/products", tokenFor(company, "ADMIN"), """
                {"name": "Sunflower oil", "pack": "1 L", "category": "OIL", "pricePaise": %d, "stock": 50}"""
                .formatted(price)), "$.id");
        assertThat(put("/visits/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "checkedInAt": "%s", "outcome": "ORDERED"}"""
                .formatted(shop, clock.instant()))).hasStatus2xxSuccessful();
        assertThat(put("/orders/" + UUID.randomUUID(), rep, """
                {"customerId": "%s", "placedAt": "%s", "lines": [{"productId": "%s", "quantity": %d}]}"""
                .formatted(shop, clock.instant(), oil, quantity))).hasStatus2xxSuccessful();
    }

    private Map<String, Object> company(MvcTestResult report, UUID id) {
        String name = asOwner().sql("select name from organization where id = ?").param(id).query(String.class).single();
        List<Map<String, Object>> found =
                JsonPath.read(body(report), "$.companies[?(@.name == '" + name + "')]");
        return found.getFirst();
    }
}
