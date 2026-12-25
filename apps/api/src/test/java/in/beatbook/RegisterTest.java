package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** A company asks to join, and whoever runs Beatbook says yes or no. */
class RegisterTest extends SocialTest {

    private static final AtomicInteger NEXT_PHONE = new AtomicInteger(500_000);

    private String owner;
    private String phone;

    @BeforeEach
    void someoneRunsBeatbook() {
        asOwner().sql("delete from company_request").update();
        PretendMail.reset();
        String ownerPhone = createPerson(createOrganization("Beatbook"), "ADMIN");
        asOwner().sql("insert into platform_owner (phone, added) values (?, 'SETTING')").param(ownerPhone).update();
        owner = tokenOf(ownerPhone);
        phone = "9700" + NEXT_PHONE.incrementAndGet();
    }

    @AfterEach
    void nobodyRunsIt() {
        asOwner().sql("delete from platform_owner").update();
        asOwner().sql("delete from social_account where lower(label) = ?").param(PretendMail.OWNER).update();
    }

    @Test
    void theOwnerGetsAMailAndAnAlertAndAfterTheirYesTheCompanyCanSignIn() throws Exception {
        MvcTestResult asked = register("Satara Agencies", phone, null);
        assertThat(asked).hasStatusOk().bodyJson().extractingPath("$.session").isNull();
        String receipt = read(asked, "$.receipt");

        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(status(receipt)).isEqualTo("WAITING");

        String mail = PretendMail.next();
        assertThat(JsonPath.<List<String>>read(mail, "$.to")).containsExactly(PretendMail.OWNER);
        assertThat(JsonPath.<String>read(mail, "$.subject")).isEqualTo("Satara Agencies wants to join Beatbook");
        assertThat(JsonPath.<String>read(mail, "$.text")).contains("Asha Kadam", "/requests").doesNotContain(PIN);
        assertThat(get("/notifications", owner)).bodyJson()
                .extractingPath("$.items[0].title").isEqualTo("Satara Agencies wants to join");

        assertThat(decide(owner, "approve", first(owner))).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(status(receipt)).isEqualTo("APPROVED");
        MvcTestResult session = login(phone, PIN);
        assertThat(read(session, "$.user.role")).isEqualTo("ADMIN");
        assertThat(read(session, "$.user.name")).isEqualTo("Asha Kadam");
        assertThat(get("/customers", read(session, "$.accessToken"))).bodyJson().extractingPath("$.total").isEqualTo(0);
        assertThat(pinsKept()).isZero();
    }

    @Test
    void afterANoNobodyCanSignInAndTheyCanAskAgain() {
        String receipt = read(register("Satara Agencies", phone, null), "$.receipt");

        assertThat(decide(owner, "decline", first(owner))).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(status(receipt)).isEqualTo("DECLINED");
        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(pinsKept()).isZero();
        assertThat(register("Satara Agencies", phone, null)).hasStatusOk();
    }

    @Test
    void aRequestIsDecidedOnce() {
        register("Satara Agencies", phone, null);
        String request = first(owner);
        decide(owner, "decline", request);

        assertThat(decide(owner, "approve", request)).hasStatus(HttpStatus.CONFLICT);
        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void nobodyElseSeesOrDecidesRequests() {
        register("Satara Agencies", phone, null);
        String request = first(owner);
        String demoOwner = createPerson(createOrganization("Beatbook demo"), "ADMIN");
        asOwner().sql("insert into platform_owner (phone, added) values (?, 'DEMO')").param(demoOwner).update();

        for (String token : List.of(tokenOf(demoOwner), tokenFor(createOrganization("Nashik Traders"), "ADMIN"))) {
            assertThat(get("/platform/requests", token)).hasStatus(HttpStatus.FORBIDDEN);
            assertThat(decide(token, "approve", request)).hasStatus(HttpStatus.FORBIDDEN);
            assertThat(decide(token, "decline", request)).hasStatus(HttpStatus.FORBIDDEN);
            assertThat(get("/me", token)).bodyJson().extractingPath("$.approver").isEqualTo(false);
        }
        assertThat(get("/platform/requests", null)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(get("/me", owner)).bodyJson().extractingPath("$.approver").isEqualTo(true);
    }

    /** Somebody everybody can sign in as may not decide, whatever their number is. */
    @Test
    void anOwnerInASharedCompanyMayNotDecide() {
        asOwner().sql("update organization set shared = true where id = (select org_id from app_user where id = ?::uuid)")
                .param(read(get("/me", owner), "$.id")).update();

        assertThat(get("/platform/requests", owner)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void whoRegistersWithGoogleSignsInWithGoogle() {
        String subject = UUID.randomUUID().toString();
        String connect = read(redeem(comeBackFrom("google", "web", subject, "asha@example.com"), VERIFIER), "$.unknown.connect");
        String receipt = read(register("Satara Agencies", phone, connect), "$.receipt");

        // On another computer they have no receipt, but the account tells who they are.
        MvcTestResult back = redeem(comeBackFrom("google", "web", subject, "asha@example.com"), VERIFIER);
        assertThat(back).bodyJson().extractingPath("$.session").isNull();
        assertThat(status(read(back, "$.receipt"))).isEqualTo("WAITING");
        assertThat(progress(receipt)).hasStatus(HttpStatus.NOT_FOUND);

        decide(owner, "approve", first(owner));

        assertThat(read(redeem(comeBackFrom("google", "web", subject, "asha@example.com"), VERIFIER), "$.session.user.phone"))
                .isEqualTo(phone);
    }

    @Test
    void theOwnersOwnCompanyNeedsNoApproval() throws Exception {
        asOwner().sql("delete from platform_owner").update();
        String connect = read(redeem(comeBackFrom("google", "web", UUID.randomUUID().toString(), "Owner@Beatbook.test"),
                VERIFIER), "$.unknown.connect");

        MvcTestResult registered = register("Beatbook HQ", phone, connect);

        String token = read(registered, "$.session.accessToken");
        assertThat(get("/me", token)).bodyJson().extractingPath("$.approver").isEqualTo(true);
        assertThat(get("/platform/requests", token)).hasStatusOk();
        assertThat(get("/platform/report", token)).hasStatusOk();
        assertThat(PretendMail.isQuiet()).isTrue();
    }

    /** Anybody can put any address into a Google account. It only counts once Google has checked it. */
    @Test
    void anAddressThatGoogleHasNotCheckedOpensNothing() {
        String connect = read(redeem(comeBackAs("google", "web", """
                {"sub": "%s", "email": "%s", "email_verified": false}""".formatted(UUID.randomUUID(), PretendMail.OWNER)),
                VERIFIER), "$.unknown.connect");

        assertThat(register("Not the owner", phone, connect)).hasStatusOk().bodyJson().extractingPath("$.session").isNull();
    }

    @Test
    void onlyTheOwnerLearnsThatANumberIsInUse() {
        String taken = createPerson(createOrganization("Nashik Traders"), "REP");

        assertThat(register("Satara Agencies", taken, null)).hasStatusOk();
        assertThat(get("/platform/requests", owner)).bodyJson().extractingPath("$[0].phoneTaken").isEqualTo(true);
        assertThat(decide(owner, "approve", first(owner))).hasStatus(HttpStatus.CONFLICT);
        assertThat(get("/platform/requests", owner)).bodyJson().extractingPath("$[0].status").isEqualTo("WAITING");
    }

    @Test
    void aMailThatFailedIsSentWithTheNextOne() throws Exception {
        PretendMail.breakDown();
        assertThat(register("Satara Agencies", phone, null)).hasStatusOk();
        assertThat(PretendMail.nextRefused()).contains("Satara Agencies");

        PretendMail.repair();
        clock.advance(Duration.ofMinutes(1));
        register("<b>Karad</b> Foods", "97005" + phone.substring(5), null);

        assertThat(PretendMail.next()).contains("Satara Agencies");
        assertThat(JsonPath.<String>read(PretendMail.next(), "$.html")).contains("&lt;b&gt;Karad").doesNotContain("<b>");
        assertThat(PretendMail.isQuiet()).isTrue();
    }

    @Test
    void nobodyCanFloodTheOwner() {
        for (int i = 0; i < 20; i++) {
            assertThat(register("Company " + i, phone, null)).hasStatusOk();
        }
        assertThat(register("One more", phone, null)).hasStatus(HttpStatus.CONFLICT);

        clock.advance(Duration.ofDays(2));
        assertThat(register("One more", phone, null)).hasStatusOk();
    }

    @Test
    void saysWhatIsMissing() {
        assertThat(post("/auth/register", null, """
                {"company": " ", "name": "", "phone": "12", "pin": "1"}""")).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.fields").asMap().containsOnlyKeys("company", "name", "phone", "pin");
    }

    /** The people of the public demo are everybody, so nothing of one visitor may reach the next. */
    @Test
    void anAccountIsNeverTiedToAPersonEverybodyCanBe() {
        UUID demo = createOrganization("Demo");
        String demoPhone = createPerson(demo, "MANAGER");
        String subject = UUID.randomUUID().toString();
        connect(tokenOf(demoPhone), comeBackFrom("google", "web", subject, "asha@example.com"));
        asOwner().sql("update organization set shared = true where id = ?").param(demo).update();
        String token = tokenOf(demoPhone);

        assertThat(get("/me", token)).bodyJson().extractingPath("$.shared").isEqualTo(true);
        assertThat(get("/me/accounts", token)).bodyJson().isStrictlyEqualTo("[]");
        assertThat(connect(token, comeBackFrom("github", "web", "1", "x"))).hasStatus(HttpStatus.FORBIDDEN);
        MvcTestResult back = redeem(comeBackFrom("google", "web", subject, "asha@example.com"), VERIFIER);
        assertThat(back).bodyJson().extractingPath("$.session").isNull();

        // Whoever it belongs to can take it with them into a company of their own.
        register("Satara Agencies", phone, read(back, "$.unknown.connect"));
        decide(owner, "approve", first(owner));
        assertThat(read(redeem(comeBackFrom("google", "web", subject, "asha@example.com"), VERIFIER), "$.session.user.phone"))
                .isEqualTo(phone);
    }

    /** Even with a mistake in the application, Postgres would not let it through. */
    @Test
    void databaseKeepsThePinsAndTheDecision() {
        register("Satara Agencies", phone, null);
        String request = first(owner);
        JdbcClient app = JdbcClient.create(appConnection);

        assertThatThrownBy(() -> app.sql("select pin_hash from company_request").query(String.class).list())
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> app.sql("update company_request set status = 'APPROVED'").update())
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> app.sql("select open_company(?::uuid)").param(request).query(UUID.class).optional())
                .hasMessageContaining("permission denied");
        assertThatThrownBy(() -> app.sql("select count(*) from platform_owner_account").query(Long.class).single())
                .hasMessageContaining("permission denied");
    }

    private MvcTestResult register(String company, String phone, String connect) {
        return post("/auth/register", null, """
                {"company": "%s", "name": "Asha Kadam", "phone": "%s", "pin": "%s", "connect": %s}"""
                .formatted(company, phone, PIN, connect == null ? null : '"' + connect + '"'));
    }

    private MvcTestResult progress(String receipt) {
        return post("/auth/register/progress", null, """
                {"receipt": "%s"}""".formatted(receipt));
    }

    private String status(String receipt) {
        return read(progress(receipt), "$.status");
    }

    private String first(String token) {
        return read(get("/platform/requests", token), "$[0].id");
    }

    private MvcTestResult decide(String token, String decision, String request) {
        return post("/platform/requests/" + request + "/" + decision, token, "");
    }

    private long pinsKept() {
        return asOwner().sql("select count(pin_hash) from company_request").query(Long.class).single();
    }
}
