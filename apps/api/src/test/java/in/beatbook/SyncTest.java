package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Phones that were offline catching up with the server, and the server with them. */
class SyncTest extends ApiTest {

    private UUID org;
    private String rep;
    private String manager;
    private String shop;
    private UUID oil;

    @BeforeEach
    void addPeopleShopAndProduct() {
        org = createOrganization("Pune West Distributors");
        rep = tokenFor(org, "REP");
        manager = tokenFor(org, "MANAGER");
        shop = read(post("/customers", manager, """
                {"name": "Sharma Kirana", "phone": "9822055501", "ownerName": "Anil"}"""), "$.id");
        oil = UUID.randomUUID();
        asOwner().sql("""
                        insert into product (id, org_id, name, pack, category, price_paise, stock)
                        values (?, ?, 'Sunflower oil', '1 L', 'OIL', 14250, 1000)""")
                .params(oil, org).update();
    }

    @Test
    void aWholeOfflineDayArrivesInOneCall() {
        UUID visit = UUID.randomUUID();
        UUID lead = UUID.randomUUID();

        MvcTestResult result = push(rep,
                operation("SAVE_VISIT", visit, """
                        {"customerId": "%s", "checkedInAt": "%s", "outcome": "ORDERED"}""".formatted(shop, Instant.now())),
                order(UUID.randomUUID(), visit),
                operation("ADD_LEAD", lead, """
                        {"name": "Hotel Swad", "valueRupees": 18500}"""),
                operation("EDIT_LEAD", lead, """
                        {"fields": {"note": {"from": null, "to": "Call on Thursday"}}}"""),
                operation("MOVE_LEAD", lead, """
                        {"stage": "QUOTED"}"""));

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.answers[*].status").asArray()
                .containsExactly("APPLIED", "APPLIED", "APPLIED", "APPLIED", "APPLIED");
        assertThat(result).bodyJson().extractingPath("$.answers[1].record.totalPaise").isEqualTo(28500);
        assertThat(get("/leads", rep)).bodyJson().extractingPath("$[0].stage").isEqualTo("QUOTED");
        assertThat(get("/leads", rep)).bodyJson().extractingPath("$[0].note").isEqualTo("Call on Thursday");
    }

    /** The phone lost the reply, so it sends the same operations while the first try may still be running. */
    @Test
    void repeatsGetTheFirstAnswerAndChangeNothing() throws Exception {
        UUID order = UUID.randomUUID();
        String operation = order(order, null);
        Callable<MvcTestResult> send = () -> push(rep, operation);

        try (var phones = Executors.newFixedThreadPool(8)) {
            for (Future<MvcTestResult> reply : phones.invokeAll(Collections.nCopies(8, send))) {
                assertThat(reply.get()).bodyJson().extractingPath("$.answers[0].status").isEqualTo("APPLIED");
            }
        }

        assertThat(countWhere("sales_order", "id = '" + order + "'")).isOne();
        assertThat(countWhere("sync_operation", "org_id = '" + org + "'")).isOne();
    }

    @Test
    void aRefusedOperationStaysRefusedAndTheRestStillGoThrough() {
        asOwner().sql("update product set active = false where id = ?").param(oil).update();
        String refused = order(UUID.randomUUID(), null);

        MvcTestResult result = push(rep, refused, operation("ADD_LEAD", UUID.randomUUID(), """
                {"name": "Hotel Swad", "valueRupees": 18500}"""));
        assertThat(result).bodyJson().extractingPath("$.answers[*].status").asArray()
                .containsExactly("REFUSED", "APPLIED");
        assertThat(result).bodyJson().extractingPath("$.answers[0].message").asString().contains("no longer sold");

        // A repeat must not succeed later, once the rep has been told no.
        asOwner().sql("update product set active = true where id = ?").param(oil).update();
        assertThat(push(rep, refused)).bodyJson().extractingPath("$.answers[0].status").isEqualTo("REFUSED");
        assertThat(countWhere("sales_order", "org_id = '" + org + "'")).isZero();
    }

    @Test
    void badOrUnknownDetailsAreRefusedInsteadOfBlockingTheQueue() {
        MvcTestResult result = push(rep,
                operation("DANCE", UUID.randomUUID(), "{}"),
                operation("ADD_LEAD", UUID.randomUUID(), """
                        {"name": "", "valueRupees": 1}"""),
                operation("ADD_LEAD", UUID.randomUUID(), """
                        {"name": "Swad", "valueRupees": "lots"}"""),
                operation("EDIT_CUSTOMER", UUID.fromString(shop), """
                        {"fields": {"phone": {"from": "9822055501", "to": "12"}}}"""),
                operation("EDIT_CUSTOMER", UUID.fromString(shop), """
                        {"fields": {"orgId": {"from": null, "to": "x"}}}"""));

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.answers[*].status").asArray()
                .containsOnly("REFUSED").hasSize(5);
        assertThat(result).bodyJson().extractingPath("$.answers[1].message").isEqualTo("Enter the shop name");
    }

    @Test
    void editsToDifferentFieldsAreBothKept() {
        officeSets("ownerName", "Anil Sharma");

        assertThat(push(rep, editPhone("9822055514"))).bodyJson()
                .extractingPath("$.answers[0].status").isEqualTo("APPLIED");
        MvcTestResult customer = get("/customers/" + shop, manager);
        assertThat(customer).bodyJson().extractingPath("$.ownerName").isEqualTo("Anil Sharma");
        assertThat(customer).bodyJson().extractingPath("$.phone").isEqualTo("9822055514");
        assertThat(get("/conflicts", manager)).bodyJson().extractingPath("$.length()").isEqualTo(0);
    }

    @Test
    void theSameFieldChangedTwiceWaitsForAManager() {
        officeSets("phone", "9822055599");

        assertThat(push(rep, editPhone("9822055514"))).bodyJson()
                .extractingPath("$.answers[0].status").isEqualTo("NEEDS_OFFICE");
        assertThat(get("/customers/" + shop, manager)).bodyJson().extractingPath("$.phone").isEqualTo("9822055599");
        assertThat(get("/conflicts", rep)).hasStatus(HttpStatus.FORBIDDEN);

        MvcTestResult open = get("/conflicts", manager);
        assertThat(open).bodyJson().extractingPath("$[0].recordName").isEqualTo("Sharma Kirana");
        assertThat(open).bodyJson().extractingPath("$[0].officeValue").isEqualTo("9822055599");
        assertThat(open).bodyJson().extractingPath("$[0].repValue").isEqualTo("9822055514");
        String id = read(open, "$[0].id");
        assertThat(pulledRecord(rep, id)).isNotNull();

        assertThat(put("/conflicts/" + id + "/choice", manager, """
                {"keep": "REP"}""")).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(get("/customers/" + shop, manager)).bodyJson().extractingPath("$.phone").isEqualTo("9822055514");
        assertThat(put("/conflicts/" + id + "/choice", manager, """
                {"keep": "OFFICE"}""")).hasStatus(HttpStatus.CONFLICT);
        assertThat(pulledRecord(rep, id)).isNull();
    }

    @Test
    void twoRepsWithTheSameChangeAgree() {
        push(rep, editPhone("9822055514"));

        assertThat(push(tokenFor(org, "REP"), editPhone("9822055514"))).bodyJson()
                .extractingPath("$.answers[0].status").isEqualTo("APPLIED");
        assertThat(get("/conflicts", manager)).bodyJson().extractingPath("$.length()").isEqualTo(0);
    }

    @Test
    void pullSendsOnlyWhatChangedSinceTheCursor() {
        MvcTestResult first = get("/sync/pull", rep);
        assertThat(first).bodyJson().extractingPath("$.changes[*].type").asArray()
                .containsExactlyInAnyOrder("CUSTOMER", "PRODUCT");
        int cursor = JsonPath.read(body(first), "$.cursor");

        assertThat(get("/sync/pull?cursor=" + cursor, rep)).bodyJson().extractingPath("$.changes").asArray().isEmpty();

        officeSets("ownerName", "Anil Sharma");
        asOwner().sql("update product set active = false where id = ?").param(oil).update();
        MvcTestResult second = get("/sync/pull?cursor=" + cursor, rep);
        assertThat(second).bodyJson().extractingPath("$.changes[0].record.ownerName").isEqualTo("Anil Sharma");
        assertThat(second).bodyJson().extractingPath("$.changes[1].id").isEqualTo(oil.toString());
        assertThat(second).bodyJson().extractingPath("$.changes[1].record").isNull();
    }

    @Test
    void aLeadGivenToAnotherRepLeavesThePhone() {
        UUID lead = UUID.randomUUID();
        push(rep, operation("ADD_LEAD", lead, """
                {"name": "Hotel Swad", "valueRupees": 18500}"""));
        assertThat(pulledRecord(rep, lead.toString())).isNotNull();

        String other = tokenFor(org, "REP");
        assertThat(put("/leads/" + lead, manager, """
                {"name": "Hotel Swad", "valueRupees": 18500, "ownerId": "%s", "version": 0}"""
                .formatted(read(get("/me", other), "$.id")))).hasStatusOk();

        assertThat(pulledRecord(rep, lead.toString())).isNull();
        assertThat(pulledRecord(other, lead.toString())).isNotNull();
    }

    /**
     * A slow writer starts first and commits last. If it had been given its number when it wrote, that number would
     * by now lie behind the phone's cursor, and its shop would never arrive.
     */
    @Test
    void aSlowWriterIsNotMissed() throws Exception {
        UUID slow = UUID.randomUUID();
        try (Connection writer = ownerConnection()) {
            insertShop(writer, slow);

            UUID quick = UUID.randomUUID();
            asOwner().sql("insert into customer (id, org_id, name) values (?, ?, 'Quick')").params(quick, org).update();
            String page = body(get("/sync/pull", rep));
            assertThat(changedIds(page)).contains(quick.toString()).doesNotContain(slow.toString());
            int cursor = JsonPath.read(page, "$.cursor");

            writer.commit();
            assertThat(changedIds(body(get("/sync/pull?cursor=" + cursor, rep)))).containsExactly(slow.toString());
        }
    }

    /** Once a writer has its number, nobody can overtake it. */
    @Test
    void writersCommitInTheOrderOfTheirNumbers() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        try (Connection writer = ownerConnection(); var others = Executors.newSingleThreadExecutor()) {
            insertShop(writer, first);
            writer.createStatement().execute("set constraints all immediate");

            Future<?> overtaking = others.submit(() ->
                    asOwner().sql("insert into customer (id, org_id, name) values (?, ?, 'Second')")
                            .params(second, org).update());
            assertThatThrownBy(() -> overtaking.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);

            writer.commit();
            overtaking.get(5, TimeUnit.SECONDS);
        }
        assertThat(changedIds(body(get("/sync/pull", rep)))).containsSubsequence(first.toString(), second.toString());
    }

    @Test
    void phonesOnlySeeTheirOwnOrganization() {
        UUID other = createOrganization("Nashik Traders");
        String outsider = tokenFor(other, "REP");

        assertThat(get("/sync/pull", outsider)).bodyJson().extractingPath("$.changes").asArray().isEmpty();
        assertThat(push(outsider, editPhone("9822055514"))).bodyJson()
                .extractingPath("$.answers[0].status").isEqualTo("REFUSED");
        assertThat(push(outsider, order(UUID.randomUUID(), null))).bodyJson()
                .extractingPath("$.answers[0].status").isEqualTo("REFUSED");

        officeSets("phone", "9822055599");
        push(rep, editPhone("9822055514"));
        String conflict = read(get("/conflicts", manager), "$[0].id");
        assertThat(put("/conflicts/" + conflict + "/choice", tokenFor(other, "MANAGER"), """
                {"keep": "REP"}""")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "MANAGER", "OFFICE"})
    void onlyRepsSync(String role) {
        String token = tokenFor(org, role);
        assertThat(get("/sync/pull", token)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(push(token)).hasStatus(HttpStatus.FORBIDDEN);
    }

    private MvcTestResult push(String token, String... operations) {
        return post("/sync/push", token, "{\"operations\": [%s]}".formatted(String.join(",", operations)));
    }

    private static String operation(String type, UUID recordId, String details) {
        return """
                {"id": "%s", "type": "%s", "recordId": "%s", "details": %s}"""
                .formatted(UUID.randomUUID(), type, recordId, details);
    }

    private String order(UUID id, UUID visit) {
        return operation("PLACE_ORDER", id, """
                {"customerId": "%s", "visitId": %s, "placedAt": "%s", "lines": [{"productId": "%s", "quantity": 2}]}"""
                .formatted(shop, visit == null ? null : "\"" + visit + "\"", Instant.now(), oil));
    }

    private String editPhone(String number) {
        return operation("EDIT_CUSTOMER", UUID.fromString(shop), """
                {"fields": {"phone": {"from": "9822055501", "to": "%s"}}}""".formatted(number));
    }

    private void officeSets(String field, String value) {
        String customer = body(get("/customers/" + shop, manager));
        assertThat(put("/customers/" + shop, manager,
                JsonPath.parse(customer).set("$." + field, value).jsonString())).hasStatusOk();
    }

    /** The record as a first pull would deliver it, or null if this phone should not have it. */
    private Object pulledRecord(String token, String id) {
        List<Object> found = JsonPath.read(body(get("/sync/pull", token)), "$.changes[?(@.id == '%s')].record".formatted(id));
        return found.getFirst();
    }

    private long countWhere(String table, String condition) {
        return asOwner().sql("select count(*) from " + table + " where " + condition).query(Long.class).single();
    }

    private Connection ownerConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(TestDatabase.POSTGRES.getJdbcUrl(),
                TestDatabase.POSTGRES.getUsername(), TestDatabase.POSTGRES.getPassword());
        connection.setAutoCommit(false);
        return connection;
    }

    private void insertShop(Connection connection, UUID id) throws SQLException {
        try (var insert = connection.prepareStatement("insert into customer (id, org_id, name) values (?, ?, 'Shop')")) {
            insert.setObject(1, id);
            insert.setObject(2, org);
            insert.execute();
        }
    }

    private static List<String> changedIds(String page) {
        return JsonPath.read(page, "$.changes[*].id");
    }
}
