package in.beatbook.sync;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A rep sees their own open questions. Once a manager answers, the phone removes it. */
@Component
class ConflictsOnPhones implements SyncedRecords {

    private final ConflictRepository conflicts;

    ConflictsOnPhones(ConflictRepository conflicts) {
        this.conflicts = conflicts;
    }

    @Override
    public String type() {
        return "CONFLICT";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        return conflicts.findAllById(ids).stream()
                .filter(conflict -> conflict.isOpen() && conflict.getRepId().equals(rep.id()))
                .collect(Collectors.toMap(Conflict::getId, ConflictView::of));
    }

    record ConflictView(UUID id, String recordType, UUID recordId, String field, String repValue, Instant createdAt) {

        static ConflictView of(Conflict conflict) {
            return new ConflictView(conflict.getId(), conflict.getRecordType(), conflict.getRecordId(),
                    conflict.getField(), conflict.getRepValue(), conflict.getCreatedAt());
        }
    }
}
