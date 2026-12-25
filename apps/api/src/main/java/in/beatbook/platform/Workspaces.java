package in.beatbook.platform;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import in.beatbook.shared.ConflictException;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The companies that work with Beatbook. As with the report, the database checks who is asking. */
@Service
class Workspaces {

    private final JdbcClient jdbc;

    Workspaces(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The newest first, and the demo last. */
    @Transactional(readOnly = true)
    List<Workspace> all(UUID asking) {
        List<Workspace> found = jdbc.sql("select * from platform_workspaces(?)").param(asking).query(Workspace.class).list();
        if (found.isEmpty()) {
            // Whoever runs Beatbook works in a company too, so they always see at least one.
            throw notAllowed();
        }
        return found;
    }

    /** Nobody can sign in to a paused company. Whoever is signed in already can go on for up to 15 minutes. */
    @Transactional
    void pause(UUID company, boolean pause, UUID asking) {
        boolean done = jdbc.sql("select pause_company(?, ?, ?) is not null").params(asking, company, pause)
                .query(Boolean.class).single();
        if (done) {
            return;
        }
        boolean may = jdbc.sql("select is_platform_owner(?)").param(asking).query(Boolean.class).single();
        throw may ? new ConflictException("Your own company and the demo can't be paused") : notAllowed();
    }

    private static AccessDeniedException notAllowed() {
        return new AccessDeniedException("Not the platform owner");
    }

    /**
     * @param admin whom to call there, or null when nobody is an admin any more
     * @param people everybody who can sign in
     */
    record Workspace(UUID id, String name, Instant since, Instant pausedAt, boolean demo, boolean own,
            String admin, String adminPhone, long people, long shops, Instant lastSeen) {
    }
}
