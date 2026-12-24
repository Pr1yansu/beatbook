package in.beatbook.chaos;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The API as a process of its own, so that it can be killed the hard way. */
class ApiProcess implements AutoCloseable {

    private static final Duration START_LIMIT = Duration.ofMinutes(1);

    private final Settings settings;
    private final Path log = Path.of("api.log");
    private final String tokenSecret = UUID.randomUUID().toString();
    private final HttpClient http = HttpClient.newHttpClient();
    private Process process;

    ApiProcess(Settings settings) throws IOException {
        this.settings = settings;
        Files.deleteIfExists(log);
    }

    /** Returns once the API answers. */
    void start() throws Exception {
        var builder = new ProcessBuilder(List.of(
                ProcessHandle.current().info().command().orElse("java"), "-jar", settings.apiJar().toAbsolutePath().normalize().toString()));
        builder.environment().putAll(Map.of(
                "SERVER_PORT", String.valueOf(settings.api().getPort()),
                "DATABASE_URL", settings.databaseUrl(),
                "DATABASE_APP_PASSWORD", "local-app",
                "DATABASE_OWNER_PASSWORD", ThrowawayDatabase.OWNER_PASSWORD,
                "TOKEN_SECRET", tokenSecret));
        builder.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
        process = builder.start();

        Instant limit = Instant.now().plus(START_LIMIT);
        while (!isHealthy()) {
            if (!process.isAlive() || Instant.now().isAfter(limit)) {
                throw new IllegalStateException("The API did not start. See " + log.toAbsolutePath());
            }
            Thread.sleep(100);
        }
    }

    /** Gives it no chance to finish what it is doing. */
    void kill() throws InterruptedException {
        process.destroyForcibly().waitFor();
    }

    @Override
    public void close() throws InterruptedException {
        if (process != null) {
            kill();
        }
    }

    private boolean isHealthy() throws InterruptedException {
        try {
            var request = HttpRequest.newBuilder(settings.api().resolve("/actuator/health"))
                    .timeout(Duration.ofSeconds(2)).build();
            return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (IOException e) {
            return false;
        }
    }
}
