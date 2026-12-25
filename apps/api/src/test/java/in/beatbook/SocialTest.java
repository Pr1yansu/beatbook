package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;

/** The way to Google or GitHub and back, for tests that need somebody who comes from there. */
abstract class SocialTest extends ApiTest {

    static final String VERIFIER = "a-secret-that-only-this-browser-knows";

    String tokenOf(String phone) {
        return read(login(phone, PIN), "$.accessToken");
    }

    MvcTestResult start(String provider, String client) {
        return api.get().uri("/auth/social/{provider}/start?client={client}&challenge={challenge}",
                provider, client, PretendProvider.sha256(VERIFIER)).exchange();
    }

    MvcTestResult done(String provider, String state, String code) {
        var call = api.get().uri("/auth/social/{provider}/done", provider).param("state", state);
        return (code == null ? call.param("error", "access_denied") : call.param("code", code)).exchange();
    }

    /** Returns the result the web app receives. */
    String comeBackFrom(String provider, String client, String subject, String email) {
        return comeBackAs(provider, client, """
                {"sub": "%s", "email": "%s", "email_verified": true}""".formatted(subject, email));
    }

    String comeBackAs(String provider, String client, String person) {
        URI page = location(start(provider, client));
        String code = PretendProvider.agree(page, person);
        return param(location(done(provider, param(page, "state"), code)), "result");
    }

    MvcTestResult redeem(String result, String verifier) {
        return post("/auth/social/session", null, resultAndVerifier(result, verifier));
    }

    MvcTestResult connect(String token, String result) {
        return post("/me/accounts", token, resultAndVerifier(result, VERIFIER));
    }

    private static String resultAndVerifier(String result, String verifier) {
        return """
                {"result": "%s", "verifier": "%s"}""".formatted(result, verifier);
    }

    static URI location(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.FOUND);
        return URI.create(result.getResponse().getHeader("Location"));
    }

    static String param(URI address, String name) {
        return UriComponentsBuilder.fromUri(address).build(true).getQueryParams().getFirst(name);
    }
}
