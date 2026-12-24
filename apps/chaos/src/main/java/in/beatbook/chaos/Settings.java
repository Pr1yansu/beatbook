package in.beatbook.chaos;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Read from the command line, as in {@code --phones=500 --orders=10000}. */
record Settings(int phones, int orders, int kills, Duration duration, Duration patience, long seed, URI api,
        Path apiJar, String databaseUrl, Path out) {

    private static final Set<String> NAMES = Set.of("phones", "orders", "kills", "seconds", "seed", "port", "api-jar",
            "database", "out");

    static Settings parse(String... arguments) {
        Map<String, String> given = new HashMap<>();
        for (String argument : arguments) {
            String[] parts = argument.replaceFirst("^--", "").split("=", 2);
            if (parts.length != 2 || !NAMES.contains(parts[0])) {
                throw new IllegalArgumentException("I do not understand " + argument);
            }
            given.put(parts[0], parts[1]);
        }
        return new Settings(
                Integer.parseInt(given.getOrDefault("phones", "200")),
                Integer.parseInt(given.getOrDefault("orders", "4000")),
                Integer.parseInt(given.getOrDefault("kills", "1")),
                Duration.ofSeconds(Long.parseLong(given.getOrDefault("seconds", "30"))),
                Duration.ofMinutes(2),
                given.containsKey("seed") ? Long.parseLong(given.get("seed")) : System.currentTimeMillis() % 1_000_000,
                URI.create("http://127.0.0.1:" + given.getOrDefault("port", "8083")),
                Path.of(given.getOrDefault("api-jar", "../api/target/api-0.1.0-SNAPSHOT.jar")),
                given.getOrDefault("database", "jdbc:postgresql://127.0.0.1:5547/beatbook_chaos"),
                Path.of(given.getOrDefault("out", "report.json")));
    }
}
