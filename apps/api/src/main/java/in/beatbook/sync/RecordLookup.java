package in.beatbook.sync;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;

import org.springframework.stereotype.Component;

/** Finds records of any type through the modules that own them. */
@Component
class RecordLookup {

    private final Map<String, SyncedRecords> sources;

    RecordLookup(List<SyncedRecords> sources) {
        this.sources = sources.stream().collect(Collectors.toMap(SyncedRecords::type, Function.identity()));
    }

    Object find(String type, UUID id, CurrentUser rep) {
        return findAll(type, List.of(id), rep).get(id);
    }

    Map<UUID, ?> findAll(String type, Collection<UUID> ids, CurrentUser rep) {
        return sources.get(type).visibleTo(rep, ids);
    }
}
