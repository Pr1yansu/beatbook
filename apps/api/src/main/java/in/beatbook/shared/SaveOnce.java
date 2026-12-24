package in.beatbook.shared;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * For things whose id is chosen by the phone. When a reply gets lost, the phone sends the same thing again,
 * sometimes while the first try is still being saved.
 */
@Component
public class SaveOnce {

    private final JdbcClient jdbc;

    SaveOnce(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Waits until nobody else is saving this id, and keeps others out until the transaction ends.
     * After this, looking the id up reliably says whether it was saved before.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void waitForTurn(UUID id) {
        jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
                .param(id.toString())
                .query((row, number) -> true)
                .single();
    }
}
