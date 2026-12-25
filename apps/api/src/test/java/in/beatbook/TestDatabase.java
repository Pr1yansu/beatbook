package in.beatbook;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** A real Postgres shared by every test, set up by the same script as the local one. */
final class TestDatabase {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("beatbook")
            .withUsername("beatbook_owner")
            .withPassword("local-owner")
            .withCopyFileToContainer(
                    MountableFile.forHostPath("../../infra/postgres/01-app-user.sql"),
                    "/docker-entrypoint-initdb.d/01-app-user.sql");

    static {
        POSTGRES.start();
    }

    private TestDatabase() {
    }

    static void addSettings(DynamicPropertyRegistry settings) {
        settings.add("DATABASE_URL", POSTGRES::getJdbcUrl);
        settings.add("DATABASE_APP_PASSWORD", () -> "local-app");
        settings.add("DATABASE_OWNER_PASSWORD", POSTGRES::getPassword);
        settings.add("TOKEN_SECRET", () -> "test-secret-that-is-at-least-32-characters");
        // Never during a test, so the tests prove that a new message does not wait for this check.
        settings.add("beatbook.whatsapp.send-every", () -> "1h");
        settings.add("WHATSAPP_APP_SECRET", () -> "test-app-secret");
        settings.add("WHATSAPP_VERIFY_TOKEN", () -> "test-verify-token");
        PretendProvider.addSettings(settings);
        PretendMail.addSettings(settings);
    }
}
