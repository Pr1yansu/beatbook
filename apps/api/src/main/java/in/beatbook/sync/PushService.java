package in.beatbook.sync;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.shared.Checked;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;
import in.beatbook.shared.SaveOnce;
import in.beatbook.sync.SyncController.Operation;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Each operation has its own transaction, so one that is refused does not undo the others. */
@Service
class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);
    private static final int TRIES = 3;

    private final Map<String, PhoneOperation<?>> operations;
    private final RecordLookup records;
    private final SaveOnce saveOnce;
    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private final JsonMapper json;
    private final Checked checked;
    private final Clock clock;

    PushService(List<PhoneOperation<?>> operations, RecordLookup records, SaveOnce saveOnce, JdbcClient jdbc,
            TransactionTemplate transaction, JsonMapper json, Checked checked, Clock clock) {
        this.operations = operations.stream().collect(Collectors.toMap(PhoneOperation::type, Function.identity()));
        this.records = records;
        this.saveOnce = saveOnce;
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.json = json;
        this.checked = checked;
        this.clock = clock;
    }

    Answer apply(Operation operation, CurrentUser rep) {
        PhoneOperation<?> kind = operations.get(operation.type());
        if (kind == null) {
            return new Answer(operation.id(), Status.REFUSED, "This app is out of date. Please update it.", null);
        }
        Outcome outcome;
        try {
            outcome = applyWithRetries(kind, operation, rep);
        } catch (ConflictException | NotFoundException e) {
            // The transaction above was undone, so the refusal is written down in one of its own.
            outcome = refuse(operation, rep, e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // Sending this again would fail the same way and hold up everything queued behind it.
            log.warn("Refused operation {}", operation.id(), e);
            outcome = refuse(operation, rep, "The server could not save this");
        }
        return new Answer(operation.id(), outcome.status(), outcome.message(),
                records.find(kind.recordType(), operation.recordId(), rep));
    }

    private Outcome refuse(Operation operation, CurrentUser rep, String reason) {
        return transaction.execute(tx -> once(operation, rep, () -> new Outcome(Status.REFUSED, reason)));
    }

    /** Someone in the office may save the same record at the same moment. Trying again is enough. */
    private Outcome applyWithRetries(PhoneOperation<?> kind, Operation operation, CurrentUser rep) {
        for (int attempt = 1; ; attempt++) {
            try {
                return transaction.execute(tx -> once(operation, rep, () -> applyNow(kind, operation, rep)));
            } catch (ConcurrencyFailureException e) {
                if (attempt == TRIES) {
                    throw e;
                }
            }
        }
    }

    /** Copies of one operation wait for each other. The first does the work, and the rest repeat its answer. */
    private Outcome once(Operation operation, CurrentUser rep, Supplier<Outcome> work) {
        saveOnce.waitForTurn(operation.id());
        return firstAnswer(operation.id()).orElseGet(() -> {
            Outcome outcome = work.get();
            jdbc.sql("""
                            insert into sync_operation (org_id, id, rep_id, type, status, message, received_at)
                            values (current_org(), ?, ?, ?, ?, ?, ?)""")
                    .params(operation.id(), rep.id(), operation.type(), outcome.status().name(), outcome.message(),
                            Timestamp.from(clock.instant()))
                    .update();
            return outcome;
        });
    }

    private Optional<Outcome> firstAnswer(UUID operationId) {
        return jdbc.sql("select status, message from sync_operation where id = ?").param(operationId)
                .query((row, number) -> new Outcome(Status.valueOf(row.getString("status")), row.getString("message")))
                .optional();
    }

    private <T> Outcome applyNow(PhoneOperation<T> kind, Operation operation, CurrentUser rep) {
        return switch (kind.apply(operation.recordId(), read(operation, kind), rep)) {
            case APPLIED -> new Outcome(Status.APPLIED, null);
            case NEEDS_OFFICE -> new Outcome(Status.NEEDS_OFFICE, "The office changed this too. A manager will choose.");
        };
    }

    private <T> T read(Operation operation, PhoneOperation<T> kind) {
        try {
            return checked.valid(json.treeToValue(operation.details(), kind.details()));
        } catch (JacksonException e) {
            throw new ConflictException("This app sent something the server could not read. Please update it.");
        }
    }

    enum Status {
        APPLIED,
        NEEDS_OFFICE,
        REFUSED
    }

    private record Outcome(Status status, String message) {
    }

    /** {@code record} is how things stand now, whatever the answer. It is null if there is nothing to show. */
    record Answer(UUID id, Status status, String message, Object record) {
    }
}
