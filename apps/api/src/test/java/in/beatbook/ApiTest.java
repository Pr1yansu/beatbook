package in.beatbook;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Starts the whole API against a real database and offers a few shortcuts for calling it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTest.Config.class)
abstract class ApiTest {

    static final String PIN = "4821";

    private static final AtomicInteger NEXT_PHONE = new AtomicInteger(100_000);

    @Autowired
    MockMvcTester api;

    /** The same restricted connection the application uses. */
    @Autowired
    DataSource appConnection;

    @Autowired
    TestClock clock;

    @Autowired
    private PasswordEncoder pins;

    @DynamicPropertySource
    static void useTestDatabase(DynamicPropertyRegistry settings) {
        TestDatabase.addSettings(settings);
    }

    @BeforeEach
    void resetClock() {
        clock.reset();
    }

    /** Connects as the table owner, which row-level security does not limit. */
    JdbcClient asOwner() {
        return JdbcClient.create(new DriverManagerDataSource(
                TestDatabase.POSTGRES.getJdbcUrl(),
                TestDatabase.POSTGRES.getUsername(),
                TestDatabase.POSTGRES.getPassword()));
    }

    UUID createOrganization(String name) {
        UUID id = UUID.randomUUID();
        asOwner().sql("insert into organization (id, name) values (?, ?)").params(id, name).update();
        return id;
    }

    /** Adds a person and returns their phone number. */
    String createPerson(UUID orgId, String role) {
        String phone = "9800" + NEXT_PHONE.incrementAndGet();
        asOwner().sql("""
                        insert into app_user (id, org_id, name, phone, role, pin_hash)
                        values (?, ?, ?, ?, ?, ?)""")
                .params(UUID.randomUUID(), orgId, role + " " + phone, phone, role, pins.encode(PIN))
                .update();
        return phone;
    }

    String tokenFor(UUID orgId, String role) {
        return read(login(createPerson(orgId, role), PIN), "$.accessToken");
    }

    MvcTestResult login(String phone, String pin) {
        return post("/auth/login", null, """
                {"phone": "%s", "pin": "%s"}""".formatted(phone, pin));
    }

    MvcTestResult get(String path, String token) {
        return api.get().uri(path).header("Authorization", "Bearer " + token).exchange();
    }

    MvcTestResult post(String path, String token, String json) {
        return send(api.post(), path, token, json);
    }

    MvcTestResult put(String path, String token, String json) {
        return send(api.put(), path, token, json);
    }

    private static MvcTestResult send(MockMvcRequestBuilder request, String path, String token, String json) {
        request.uri(path).contentType(MediaType.APPLICATION_JSON).content(json);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return request.exchange();
    }

    static String read(MvcTestResult result, String jsonPath) {
        return JsonPath.read(body(result), jsonPath);
    }

    static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }
}
