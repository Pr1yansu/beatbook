package in.beatbook.sync;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConflictService {

    private final ConflictRepository conflicts;
    private final Map<String, EditableFields> records;
    private final PeopleDirectory people;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ConflictService(ConflictRepository conflicts, List<EditableFields> records, PeopleDirectory people,
            ApplicationEventPublisher events, Clock clock) {
        this.conflicts = conflicts;
        this.records = records.stream().collect(Collectors.toMap(EditableFields::recordType, Function.identity()));
        this.people = people;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<ConflictView> open(CurrentUser manager) {
        List<Conflict> open = conflicts.findByResolvedAtIsNullOrderByCreatedAt();
        Map<UUID, String> names = people.namesOf(open.stream().map(Conflict::getRepId).collect(Collectors.toSet()));
        return open.stream()
                .map(conflict -> {
                    Map<String, String> now = fieldsOf(conflict).read(conflict.getRecordId(), manager);
                    return new ConflictView(conflict.getId(), conflict.getRecordType(), conflict.getRecordId(),
                            now.get("name"), conflict.getField(), now.get(conflict.getField()),
                            conflict.getRepValue(), names.get(conflict.getRepId()), conflict.getCreatedAt());
                })
                .toList();
    }

    @Transactional
    void resolve(UUID id, boolean keepRep, CurrentUser manager) {
        Conflict conflict = conflicts.findAndLock(id).orElseThrow(() -> new NotFoundException("No such conflict"));
        if (!conflict.isOpen()) {
            throw new ConflictException("Someone already settled this one");
        }
        EditableFields record = fieldsOf(conflict);
        Map<String, String> values = record.read(conflict.getRecordId(), manager);
        String recordName = values.get("name");
        if (keepRep) {
            values.put(conflict.getField(), conflict.getRepValue());
            record.write(conflict.getRecordId(), values, manager);
        }
        conflict.resolve(keepRep, manager.id(), clock.instant());
        events.publishEvent(new ConflictSettled(conflict.getRecordId(), recordName, conflict.getRepId(), keepRep));
    }

    private EditableFields fieldsOf(Conflict conflict) {
        return records.get(conflict.getRecordType());
    }

    record ConflictView(UUID id, String recordType, UUID recordId, String recordName, String field,
            String officeValue, String repValue, String repName, Instant createdAt) {
    }
}
