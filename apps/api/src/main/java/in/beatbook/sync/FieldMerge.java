package in.beatbook.sync;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.shared.ConflictException;
import in.beatbook.sync.PhoneOperation.Result;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Combines a rep's offline edit with whatever the office did meanwhile. Edits to different fields are both kept.
 * When both changed the same field, the office's value stays and a manager is asked to choose.
 */
@Component
public class FieldMerge {

    private final ConflictRepository conflicts;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    FieldMerge(ConflictRepository conflicts, ApplicationEventPublisher events, Clock clock) {
        this.conflicts = conflicts;
        this.events = events;
        this.clock = clock;
    }

    public Result merge(EditableFields record, UUID recordId, RecordEdit edit, CurrentUser rep) {
        Map<String, String> now = record.read(recordId, rep);
        Map<String, String> merged = new HashMap<>(now);
        Result result = Result.APPLIED;

        for (var entry : edit.fields().entrySet()) {
            String field = entry.getKey();
            RecordEdit.Change change = entry.getValue();
            if (!now.containsKey(field)) {
                throw new ConflictException("This app is out of date. Please update it.");
            }
            String current = now.get(field);
            if (Objects.equals(current, change.from())) {
                merged.put(field, change.to());
            } else if (!Objects.equals(current, change.to())) {
                askManager(record.recordType(), recordId, now.get("name"), field, change.to(), rep);
                result = Result.NEEDS_OFFICE;
            }
        }

        if (!merged.equals(now)) {
            record.write(recordId, merged, rep);
        }
        return result;
    }

    private void askManager(String recordType, UUID recordId, String recordName, String field, String value,
            CurrentUser rep) {
        conflicts.findByRecordTypeAndRecordIdAndFieldAndRepIdAndResolvedAtIsNull(recordType, recordId, field, rep.id())
                .ifPresentOrElse(
                        open -> open.changeRepValue(value),
                        () -> {
                            conflicts.save(new Conflict(recordType, recordId, field, rep.id(), value, clock.instant()));
                            events.publishEvent(new ConflictRaised(recordId, recordName, rep.id()));
                        });
    }
}
