package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class LeadPipelineTest extends ApiTest {

    private UUID org;
    private String manager;
    private String rep;
    private String repId;

    @BeforeEach
    void addTeam() {
        org = createOrganization("Pune West Distributors");
        manager = tokenFor(org, "MANAGER");
        rep = tokenFor(org, "REP");
        repId = read(get("/me", rep), "$.id");
    }

    @Test
    void managerMovesALeadAllTheWayToWon() {
        String lead = addLead("Shree Mart");

        assertThat(move(lead, "CONTACTED", 0, manager)).hasStatusOk();
        assertThat(move(lead, "QUOTED", 1, manager)).hasStatusOk();
        assertThat(move(lead, "WON", 2, manager)).hasStatusOk()
                .bodyJson().extractingPath("$.stage").isEqualTo("WON");

        assertThat(get("/leads/" + lead + "/history", manager)).hasStatusOk()
                .bodyJson().extractingPath("$[*].to").asArray()
                .containsExactly("WON", "QUOTED", "CONTACTED", "NEW");
    }

    @Test
    void leadsSayWhereTheyCanGoNext() {
        addLead("Green Basket");

        assertThat(get("/leads", manager)).bodyJson().extractingPath("$[0].nextStages").asArray()
                .containsExactly("CONTACTED", "QUOTED", "LOST");
    }

    @Test
    void winningALeadAddsItAsACustomer() {
        String lead = addLead("Hotel Swad");
        move(lead, "QUOTED", 0, manager);
        assertThat(get("/customers?name=Hotel Swad", manager)).bodyJson().extractingPath("$.total").isEqualTo(0);

        move(lead, "WON", 1, manager);

        assertThat(get("/customers?name=Hotel Swad", manager)).bodyJson().extractingPath("$.total").isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"NEW, WON", "CONTACTED, WON", "WON, QUOTED", "WON, LOST", "LOST, QUOTED", "LOST, WON", "QUOTED, QUOTED"})
    void someMovesAreRefused(String from, String to) {
        String lead = addLead("Patil Bakery");
        asOwner().sql("update lead set stage = ? where id = ?").params(from, UUID.fromString(lead)).update();

        assertThat(move(lead, to, 0, manager)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void movingAnOldCopyIsRefusedAndChangesNothing() {
        String lead = addLead("Green Basket");
        move(lead, "CONTACTED", 0, manager);

        assertThat(move(lead, "QUOTED", 0, rep)).hasStatus(HttpStatus.CONFLICT);
        assertThat(get("/leads", manager)).bodyJson().extractingPath("$[0].stage").isEqualTo("CONTACTED");
    }

    @Test
    void repsSeeAndMoveOnlyTheirOwnLeads() {
        String lead = addLead("Shree Mart");
        String otherRep = tokenFor(org, "REP");

        assertThat(get("/leads", rep)).bodyJson().extractingPath("$.length()").isEqualTo(1);
        assertThat(get("/leads", otherRep)).bodyJson().extractingPath("$.length()").isEqualTo(0);
        assertThat(move(lead, "CONTACTED", 0, otherRep)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(get("/leads/" + lead + "/history", otherRep)).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void aRepCannotAddALeadInSomeoneElsesName() {
        String otherRep = tokenFor(org, "REP");

        assertThat(post("/leads", otherRep, newLead("Baner Bites", repId))).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.ownerId").isEqualTo(read(get("/me", otherRep), "$.id"));
    }

    @Test
    void adminCanLookButNotMoveAndOfficeSeesNothing() {
        String lead = addLead("Shree Mart");
        String admin = tokenFor(org, "ADMIN");
        String office = tokenFor(org, "OFFICE");

        assertThat(get("/leads", admin)).hasStatusOk();
        assertThat(move(lead, "CONTACTED", 0, admin)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(get("/leads", office)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void otherOrganizationsCannotTouchALead() {
        String lead = addLead("Shree Mart");
        UUID other = createOrganization("Nashik Traders");
        String outsider = tokenFor(other, "MANAGER");

        assertThat(get("/leads", outsider)).bodyJson().extractingPath("$.length()").isEqualTo(0);
        assertThat(move(lead, "CONTACTED", 0, outsider)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(post("/leads", outsider, newLead("Planted", repId))).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void wonLeadsLeaveTheBoardAfterThirtyDays() {
        String lead = addLead("Shree Mart");
        move(lead, "QUOTED", 0, manager);
        move(lead, "WON", 1, manager);
        assertThat(get("/leads", manager)).bodyJson().extractingPath("$.length()").isEqualTo(1);

        asOwner().sql("update lead set stage_changed_at = stage_changed_at - interval '31 days' where id = ?")
                .param(UUID.fromString(lead)).update();
        assertThat(get("/leads", manager)).bodyJson().extractingPath("$.length()").isEqualTo(0);
    }

    @Test
    void editingALeadKeepsItsStage() {
        String lead = addLead("Shree Mart");
        move(lead, "QUOTED", 0, manager);

        MvcTestResult result = put("/leads/" + lead, manager, """
                {"name": "Shree Mart", "valueRupees": 41000, "ownerId": "%s", "version": 1}""".formatted(repId));

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.valueRupees").isEqualTo(41000);
        assertThat(result).bodyJson().extractingPath("$.stage").isEqualTo("QUOTED");
    }

    private String addLead(String name) {
        MvcTestResult result = post("/leads", manager, newLead(name, repId));
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return read(result, "$.id");
    }

    private MvcTestResult move(String lead, String stage, int version, String token) {
        return put("/leads/" + lead + "/stage", token, """
                {"stage": "%s", "version": %d}""".formatted(stage, version));
    }

    private static String newLead(String name, String ownerId) {
        return """
                {"name": "%s", "phone": "98220 11111", "valueRupees": 32000, "ownerId": "%s"}"""
                .formatted(name, ownerId);
    }
}
