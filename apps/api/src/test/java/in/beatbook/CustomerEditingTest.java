package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;

class CustomerEditingTest extends ApiTest {

    private String token;
    private String customer;

    @BeforeEach
    void addCustomer() {
        token = tokenFor(createOrganization("Pune West Distributors"), "OFFICE");
        customer = "/customers/" + read(post("/customers", token, """
                {"name": "Sharma Kirana", "phone": "98220 55501"}"""), "$.id");
    }

    @Test
    void newNumberIsSaved() {
        assertThat(put(customer, token, withPhone("98220 55514", 0))).hasStatusOk();

        assertThat(get(customer, token)).bodyJson().extractingPath("$.phone").isEqualTo("9822055514");
    }

    @Test
    void secondPersonToSaveIsToldInsteadOfOverwriting() {
        put(customer, token, withPhone("98220 55514", 0));

        assertThat(put(customer, token, withPhone("98220 55573", 0))).hasStatus(HttpStatus.CONFLICT);
        assertThat(get(customer, token)).bodyJson().extractingPath("$.phone").isEqualTo("9822055514");
    }

    @Test
    void anotherOrganizationCannotEditIt() {
        String outsider = tokenFor(createOrganization("Nashik Traders"), "ADMIN");

        assertThat(put(customer, outsider, withPhone("98220 55573", 0))).hasStatus(HttpStatus.NOT_FOUND);
    }

    private static String withPhone(String phone, int version) {
        return """
                {"name": "Sharma Kirana", "phone": "%s", "version": %d}""".formatted(phone, version);
    }
}
