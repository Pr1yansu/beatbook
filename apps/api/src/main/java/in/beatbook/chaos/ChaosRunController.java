package in.beatbook.chaos;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChaosRunController {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    ChaosRunController(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    /** The latest runs, newest first. The report is passed on exactly as the lab wrote it. */
    @GetMapping("/chaos/runs")
    @PreAuthorize("hasRole('ADMIN')")
    List<Run> latest() {
        return jdbc.sql("select id, ran_at, report::text as report from chaos_run order by ran_at desc limit 10")
                .query((row, number) -> new Run(row.getObject("id", UUID.class),
                        row.getTimestamp("ran_at").toInstant(), json.readTree(row.getString("report"))))
                .list();
    }

    record Run(UUID id, Instant ranAt, JsonNode report) {
    }
}
