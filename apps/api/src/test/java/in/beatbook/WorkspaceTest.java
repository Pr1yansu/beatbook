package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Every company has a workspace, and whoever runs Beatbook can pause one. */
class WorkspaceTest extends ApiTest {

    private UUID pune;
    private UUID beatbook;
    private String owner;

    @BeforeEach
    void aCompanyAndSomeoneWhoRunsBeatbook() {
        pune = createOrganization("Pune " + UUID.randomUUID());
        beatbook = createOrganization("Beatbook " + UUID.randomUUID());
        String ownerPhone = createPerson(beatbook, "ADMIN");
        asOwner().sql("insert into platform_owner (phone) values (?)").param(ownerPhone).update();
        owner = read(login(ownerPhone, PIN), "$.accessToken");
    }

    @AfterEach
    void nobodyRunsItAndThereIsNoDemo() {
        asOwner().sql("delete from platform_owner").update();
        asOwner().sql("update organization set shared = false").update();
    }

    @Test
    void theOwnerSeesEveryCompanyAndWhomToCall() {
        String admin = createPerson(pune, "ADMIN");
        createPerson(pune, "REP");

        assertThat(workspace(pune)).containsEntry("adminPhone", admin).containsEntry("people", 2)
                .containsEntry("shops", 0).containsEntry("pausedAt", null).containsEntry("own", false);
        assertThat(workspace(beatbook)).containsEntry("own", true);
    }

    @Test
    void nobodyCanSignInToAPausedCompanyAndNothingIsLost() {
        String rep = createPerson(pune, "REP");
        MvcTestResult signedIn = login(rep, PIN);
        String refresh = read(signedIn, "$.refreshToken");

        assertThat(pause(pune)).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(workspace(pune).get("pausedAt")).isNotNull();
        assertThat(login(rep, PIN)).hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson().extractingPath("$.detail").asString().contains("is paused");
        assertThat(login(rep, "9999")).as("only somebody who works there is told").hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(refresh)).hasStatus(HttpStatus.FORBIDDEN);

        assertThat(post("/platform/companies/" + pune + "/reopen", owner, "")).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(workspace(pune)).containsEntry("pausedAt", null);
        assertThat(refresh(refresh)).as("the phone carries on with what it had").hasStatusOk();
        assertThat(login(rep, PIN)).hasStatusOk();
    }

    @Test
    void theOwnCompanyAndTheDemoCannotBePaused() {
        asOwner().sql("update organization set shared = true where id = ?").param(pune).update();

        assertThat(pause(beatbook)).hasStatus(HttpStatus.CONFLICT);
        assertThat(pause(pune)).hasStatus(HttpStatus.CONFLICT);
        assertThat(workspace(pune)).containsEntry("demo", true).containsEntry("pausedAt", null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "MANAGER", "OFFICE", "REP"})
    void nobodyElseSeesOrPausesCompanies(String role) {
        String token = tokenFor(pune, role);

        assertThat(get("/platform/companies", token)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(post("/platform/companies/" + beatbook + "/pause", token, "")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(workspace(beatbook)).containsEntry("pausedAt", null);
    }

    @Test
    void anAdminRenamesTheirOwnCompanyAndNoOther() {
        String admin = tokenFor(pune, "ADMIN");

        assertThat(rename(admin, " Pune West ")).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(get("/me", admin)).bodyJson().extractingPath("$.company").isEqualTo("Pune West");
        assertThat(get("/me", owner)).bodyJson().extractingPath("$.company").asString().startsWith("Beatbook ");
        assertThat(rename(tokenFor(pune, "MANAGER"), "Mine")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(rename(admin, " ")).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.fields.name").isEqualTo("Enter the name of your company");
    }

    @Test
    void visitorsLookAroundInTheDemoWithoutAPin() {
        assertThat(demo("MANAGER")).hasStatus(HttpStatus.NOT_FOUND);
        createPerson(pune, "MANAGER");
        asOwner().sql("update organization set shared = true where id = ?").param(pune).update();

        MvcTestResult manager = demo("MANAGER");

        assertThat(manager).bodyJson().extractingPath("$.user.role").isEqualTo("MANAGER");
        assertThat(manager).bodyJson().extractingPath("$.user.shared").isEqualTo(true);
        assertThat(get("/customers", read(manager, "$.accessToken"))).hasStatusOk();
        assertThat(demo("OFFICE")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(demo("OWNER")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    /** Otherwise one visitor could lock out the next. */
    @Test
    void visitorsCannotChangeWhoTheDemoIs() {
        createPerson(pune, "ADMIN");
        String rep = createPerson(pune, "REP");
        asOwner().sql("update organization set shared = true where id = ?").param(pune).update();
        String visitor = read(demo("ADMIN"), "$.accessToken");
        String repId = asOwner().sql("select id from app_user where phone = ?").param(rep).query(String.class).single();

        assertThat(put("/people/" + repId + "/active", visitor, """
                {"active": false}""")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(post("/people", visitor, """
                {"name": "Kiran Jadhav", "phone": "9711122255", "role": "REP", "pin": "1357"}""")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(rename(visitor, "Mine")).hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson().extractingPath("$.detail").asString().startsWith("Everybody shares this demo");
    }

    private MvcTestResult pause(UUID company) {
        return post("/platform/companies/" + company + "/pause", owner, "");
    }

    private MvcTestResult refresh(String token) {
        return post("/auth/refresh", null, """
                {"refreshToken": "%s"}""".formatted(token));
    }

    private MvcTestResult rename(String token, String name) {
        return put("/company", token, """
                {"name": "%s"}""".formatted(name));
    }

    private MvcTestResult demo(String role) {
        return post("/auth/demo", null, """
                {"role": "%s"}""".formatted(role));
    }

    private Map<String, Object> workspace(UUID id) {
        List<Map<String, Object>> found =
                JsonPath.read(body(get("/platform/companies", owner)), "$[?(@.id == '" + id + "')]");
        return found.getFirst();
    }
}
