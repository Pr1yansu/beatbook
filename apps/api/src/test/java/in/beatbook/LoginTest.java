package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class LoginTest extends ApiTest {

    private String phone;

    @BeforeEach
    void addRep() {
        UUID org = createOrganization("Pune West Distributors");
        phone = createPerson(org, "REP");
    }

    @Test
    void rightPinSignsIn() {
        MvcTestResult result = login(phone, PIN);

        assertThat(result).hasStatusOk();
        assertThat(read(result, "$.user.role")).isEqualTo("REP");
        assertThat(get("/me", read(result, "$.accessToken"))).hasStatusOk()
                .bodyJson().extractingPath("$.phone").isEqualTo(phone);
    }

    @Test
    void phoneNumberCanBeTypedWithSpacesAndCountryCode() {
        String typed = "+91 " + phone.substring(0, 5) + " " + phone.substring(5);

        assertThat(login(typed, PIN)).hasStatusOk();
    }

    @Test
    void wrongPinAndUnknownNumberLookTheSame() {
        MvcTestResult wrongPin = login(phone, "0000");
        MvcTestResult unknownNumber = login("9700000000", PIN);

        assertThat(wrongPin).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(unknownNumber).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(read(wrongPin, "$.detail")).isEqualTo(read(unknownNumber, "$.detail"));
    }

    @Test
    void fiveWrongPinsLockTheAccountForFifteenMinutes() {
        for (int i = 0; i < 5; i++) {
            login(phone, "0000");
        }
        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);

        clock.advance(Duration.ofMinutes(16));
        assertThat(login(phone, PIN)).hasStatusOk();
    }

    @Test
    void refreshReplacesTheToken() {
        String first = read(login(phone, PIN), "$.refreshToken");
        MvcTestResult result = refresh(first);

        assertThat(result).hasStatusOk();
        assertThat(read(result, "$.refreshToken")).isNotEqualTo(first);
        assertThat(get("/me", read(result, "$.accessToken"))).hasStatusOk();
    }

    @Test
    void retryAfterLosingSignalStillWorks() {
        String token = read(login(phone, PIN), "$.refreshToken");
        refresh(token);

        clock.advance(Duration.ofSeconds(10));
        assertThat(refresh(token)).hasStatusOk();
    }

    @Test
    void reusingAnOldTokenSignsThePhoneOut() {
        String old = read(login(phone, PIN), "$.refreshToken");
        String current = read(refresh(old), "$.refreshToken");

        clock.advance(Duration.ofMinutes(1));
        assertThat(refresh(old)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(current)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshTokensExpire() {
        String token = read(login(phone, PIN), "$.refreshToken");

        clock.advance(Duration.ofDays(31));
        assertThat(refresh(token)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void logoutEndsTheSession() {
        String token = read(login(phone, PIN), "$.refreshToken");

        assertThat(post("/auth/logout", null, body(token))).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(refresh(token)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void deactivatedPersonCannotSignInOrRefresh() {
        String token = read(login(phone, PIN), "$.refreshToken");
        asOwner().sql("update app_user set active = false where phone = ?").param(phone).update();

        assertThat(login(phone, PIN)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(token)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private MvcTestResult refresh(String token) {
        return post("/auth/refresh", null, body(token));
    }

    private static String body(String token) {
        return """
                {"refreshToken": "%s"}""".formatted(token);
    }
}
