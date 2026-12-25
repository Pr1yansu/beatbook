package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

class SocialSignInTest extends ApiTest {

    private static final String VERIFIER = "a-secret-that-only-this-browser-knows";

    private String phone;
    private String subject;

    @BeforeEach
    void addManager() {
        phone = createPerson(createOrganization("Pune West Distributors"), "MANAGER");
        subject = UUID.randomUUID().toString();
    }

    @Test
    void onlyProvidersThatAreSetUpAreOffered() {
        assertThat(api.get().uri("/auth/social")).hasStatusOk().bodyJson().isStrictlyEqualTo("[\"google\", \"github\"]");
        assertThat(start("facebook", "web")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(start("myspace", "web")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void anUnknownAccountIsConnectedByOneNormalSignInAndWorksAloneAfterThat() {
        MvcTestResult first = redeem(comeBackFrom("google", "web"), VERIFIER);
        assertThat(first).hasStatusOk().bodyJson().extractingPath("$.session").isNull();
        assertThat(read(first, "$.unknown.label")).isEqualTo("meera@example.com");

        assertThat(loginAndConnect(PIN, read(first, "$.unknown.connect"))).hasStatusOk();

        MvcTestResult second = redeem(comeBackFrom("google", "web"), VERIFIER);
        assertThat(read(second, "$.session.user.phone")).isEqualTo(phone);
        assertThat(get("/me", read(second, "$.session.accessToken"))).hasStatusOk();
    }

    @Test
    void somebodyWhoIsSignedInConnectsAnUnknownAccountWithoutTheirPin() {
        String connect = read(redeem(comeBackFrom("google", "web"), VERIFIER), "$.unknown.connect");

        assertThat(connectUnknown(null, connect)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(connectUnknown(tokenOf(phone), connect)).hasStatusOk()
                .bodyJson().extractingPath("$[0].label").isEqualTo("meera@example.com");
        assertThat(connectUnknown(tokenOf(phone), connect)).hasStatus(HttpStatus.GONE);
        assertThat(read(redeem(comeBackFrom("google", "web"), VERIFIER), "$.session.user.phone")).isEqualTo(phone);
    }

    @Test
    void aWrongPinConnectsNothing() {
        String connect = read(redeem(comeBackFrom("google", "web"), VERIFIER), "$.unknown.connect");

        assertThat(loginAndConnect("0000", connect)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(redeem(comeBackFrom("google", "web"), VERIFIER)).bodyJson().extractingPath("$.session").isNull();
        // The ticket is still good, so a typing mistake does not mean starting again.
        assertThat(loginAndConnect(PIN, connect)).hasStatusOk();
        assertThat(redeem(comeBackFrom("google", "web"), VERIFIER)).bodyJson().extractingPath("$.session").isNotNull();
    }

    @Test
    void aResultIsWorthNothingInAnotherBrowser() {
        String stolen = comeBackFrom("google", "web");

        assertThat(redeem(stolen, "somebody-elses-secret")).hasStatus(HttpStatus.GONE);
    }

    @Test
    void aResultWorksOnceAndNotForLong() {
        String used = comeBackFrom("google", "web");
        assertThat(redeem(used, VERIFIER)).hasStatusOk();
        assertThat(redeem(used, VERIFIER)).hasStatus(HttpStatus.GONE);

        String late = comeBackFrom("google", "web");
        clock.advance(Duration.ofMinutes(3));
        assertThat(redeem(late, VERIFIER)).hasStatus(HttpStatus.GONE);
    }

    @Test
    void thePhoneAppGetsItsResultBackInTheApp() {
        URI page = location(start("github", "app"));
        String code = PretendProvider.agree(page, "{\"id\": 583231, \"login\": \"octocat\"}");

        assertThat(location(done("github", param(page, "state"), code))).hasScheme("app.beatbook.rep");
    }

    @Test
    void peopleWhoCancelOrComeWithAStrangeStateGetBackToTheSignInPage() {
        URI page = location(start("google", "web"));

        assertThat(param(location(done("google", param(page, "state"), null)), "problem")).isEqualTo("cancelled");
        assertThat(param(location(done("google", "made-up", "code")), "problem")).isEqualTo("expired");
        assertThat(param(location(done("google", param(location(start("google", "web")), "state"), "made-up")),
                "problem")).isEqualTo("failed");
        // A state belongs to one provider.
        assertThat(param(location(done("github", param(location(start("google", "web")), "state"), "code")),
                "problem")).isEqualTo("expired");
    }

    @Test
    void anAccountBelongsToOnePersonInAllOrganisations() {
        String mine = tokenOf(phone);
        assertThat(connect(mine, comeBackFrom("google", "web"))).hasStatusOk()
                .bodyJson().extractingPath("$[0].label").isEqualTo("meera@example.com");
        assertThat(connect(mine, comeBackFrom("google", "web"))).hasStatusOk();

        String other = tokenFor(createOrganization("Nashik Traders"), "ADMIN");
        assertThat(connect(other, comeBackFrom("google", "web"))).hasStatus(HttpStatus.CONFLICT);
        assertThat(get("/me/accounts", other)).bodyJson().isStrictlyEqualTo("[]");
    }

    @Test
    void aDisconnectedAccountNoLongerSignsIn() {
        String token = tokenOf(phone);
        connect(token, comeBackFrom("google", "web"));

        assertThat(api.delete().uri("/me/accounts/google").header("Authorization", "Bearer " + token)).hasStatusOk()
                .bodyJson().isStrictlyEqualTo("[]");
        assertThat(redeem(comeBackFrom("google", "web"), VERIFIER)).bodyJson().extractingPath("$.session").isNull();
    }

    @Test
    void somebodyWhoLeftCannotUseTheirAccount() {
        connect(tokenOf(phone), comeBackFrom("google", "web"));
        asOwner().sql("update app_user set active = false where phone = ?").param(phone).update();

        assertThat(redeem(comeBackFrom("google", "web"), VERIFIER)).bodyJson().extractingPath("$.session").isNull();
    }

    private String tokenOf(String phone) {
        return read(login(phone, PIN), "$.accessToken");
    }

    private MvcTestResult start(String provider, String client) {
        return api.get().uri("/auth/social/{provider}/start?client={client}&challenge={challenge}",
                provider, client, PretendProvider.sha256(VERIFIER)).exchange();
    }

    private MvcTestResult done(String provider, String state, String code) {
        var call = api.get().uri("/auth/social/{provider}/done", provider).param("state", state);
        return (code == null ? call.param("error", "access_denied") : call.param("code", code)).exchange();
    }

    /** The whole way to the provider and back. Returns the result the web app receives. */
    private String comeBackFrom(String provider, String client) {
        URI page = location(start(provider, client));
        String code = PretendProvider.agree(page,
                "{\"sub\": \"%s\", \"email\": \"meera@example.com\"}".formatted(subject));
        return param(location(done(provider, param(page, "state"), code)), "result");
    }

    private MvcTestResult redeem(String result, String verifier) {
        return post("/auth/social/session", null, body(result, verifier));
    }

    private MvcTestResult connect(String token, String result) {
        return post("/me/accounts", token, body(result, VERIFIER));
    }

    private MvcTestResult connectUnknown(String token, String connect) {
        return post("/me/accounts/unknown", token, """
                {"connect": "%s"}""".formatted(connect));
    }

    private MvcTestResult loginAndConnect(String pin, String connect) {
        return post("/auth/login", null, """
                {"phone": "%s", "pin": "%s", "connect": "%s"}""".formatted(phone, pin, connect));
    }

    private static String body(String result, String verifier) {
        return """
                {"result": "%s", "verifier": "%s"}""".formatted(result, verifier);
    }

    private static URI location(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.FOUND);
        return URI.create(result.getResponse().getHeader("Location"));
    }

    private static String param(URI address, String name) {
        return UriComponentsBuilder.fromUri(address).build(true).getQueryParams().getFirst(name);
    }
}
