package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpStatus;

class PeopleTest extends ApiTest {

    private UUID org;

    @BeforeEach
    void addOrganization() {
        org = createOrganization("Pune West Distributors");
    }

    @Test
    void adminAddsARepWhoCanThenSignIn() {
        String admin = tokenFor(org, "ADMIN");

        assertThat(post("/people", admin, newPerson("97111 22233"))).hasStatus(HttpStatus.CREATED);
        assertThat(login("9711122233", "1357")).hasStatusOk();
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "OFFICE", "REP"})
    void onlyAdminsManagePeople(String role) {
        String token = tokenFor(org, role);

        assertThat(get("/people", token)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(post("/people", token, newPerson("9711122244"))).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void aPhoneNumberBelongsToOnePerson() {
        String admin = tokenFor(org, "ADMIN");
        String taken = createPerson(org, "REP");

        assertThat(post("/people", admin, newPerson(taken))).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void badFieldsAreNamed() {
        String admin = tokenFor(org, "ADMIN");

        assertThat(post("/people", admin, newPerson("12345"))).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.fields.phone").isEqualTo("Enter a 10-digit mobile number");
    }

    @Test
    void callsWithoutATokenAreRefused() {
        assertThat(api.get().uri("/people")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.get().uri("/customers")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static String newPerson(String phone) {
        return """
                {"name": "Kiran Jadhav", "phone": "%s", "role": "REP", "area": "Wakad", "pin": "1357"}"""
                .formatted(phone);
    }
}
