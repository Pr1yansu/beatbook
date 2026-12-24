package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import in.beatbook.tenancy.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Milestone 1's promise: one organisation can never read or change another's data. */
class TenantIsolationTest extends ApiTest {

    private UUID pune;
    private UUID nashik;
    private String puneToken;
    private String nashikToken;
    private String nashikCustomer;

    @BeforeEach
    void twoOrganizations() {
        pune = createOrganization("Pune West Distributors");
        nashik = createOrganization("Nashik Traders");
        puneToken = tokenFor(pune, "MANAGER");
        nashikToken = tokenFor(nashik, "MANAGER");
        nashikCustomer = read(post("/customers", nashikToken, """
                {"name": "Godavari Stores"}"""), "$.id");
    }

    @Test
    void ownerSeesTheirCustomer() {
        assertThat(get("/customers/" + nashikCustomer, nashikToken)).hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("Godavari Stores");
    }

    @Test
    void otherOrganizationGetsNotFound() {
        assertThat(get("/customers/" + nashikCustomer, puneToken)).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void searchLeavesOutOtherOrganizations() {
        assertThat(get("/customers?name=Godavari", puneToken)).hasStatusOk()
                .bodyJson().extractingPath("$.total").isEqualTo(0);
    }

    @Test
    void orgIdInTheRequestBodyIsIgnored() {
        String id = read(post("/customers", puneToken, """
                {"name": "Sharma Kirana", "orgId": "%s"}""".formatted(nashik)), "$.id");

        assertThat(get("/customers/" + id, puneToken)).hasStatusOk();
        assertThat(get("/customers/" + id, nashikToken)).hasStatus(HttpStatus.NOT_FOUND);
    }

    /** Plain SQL skips Hibernate's filter, which leaves Postgres as the only guard. */
    @Test
    void databaseHidesOtherOrganizationsFromPlainSql() {
        try (var ignored = TenantContext.enter(pune)) {
            assertThat(countCustomers()).isZero();
        }
        try (var ignored = TenantContext.enter(nashik)) {
            assertThat(countCustomers()).isOne();
        }
    }

    @Test
    void databaseShowsNothingWhenNobodyIsSignedIn() {
        try (var ignored = TenantContext.enter(nashik)) {
            assertThat(countCustomers()).isOne();
        }
        // The pool hands back the same connection, so this also proves the old value was cleared.
        assertThat(countCustomers()).isZero();
    }

    @Test
    void databaseRefusesToWriteIntoAnotherOrganization() {
        try (var ignored = TenantContext.enter(pune)) {
            var insert = JdbcClient.create(appConnection)
                    .sql("insert into customer (id, org_id, name) values (?, ?, 'Planted')")
                    .params(UUID.randomUUID(), nashik);

            assertThatThrownBy(insert::update).hasMessageContaining("row-level security");
        }
    }

    private long countCustomers() {
        return JdbcClient.create(appConnection).sql("select count(*) from customer").query(Long.class).single();
    }
}
