package in.beatbook.visits;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** The last three months at every shop, whoever visited. A new rep needs to know what happened before. */
@Component
class VisitsOnPhones implements SyncedRecords {

    private static final Duration HISTORY = Duration.ofDays(90);

    private final VisitRepository visits;
    private final PeopleDirectory people;
    private final Clock clock;

    VisitsOnPhones(VisitRepository visits, PeopleDirectory people, Clock clock) {
        this.visits = visits;
        this.people = people;
        this.clock = clock;
    }

    @Override
    public String type() {
        return "VISIT";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        Instant oldest = clock.instant().minus(HISTORY);
        List<Visit> recent = visits.findAllById(ids).stream()
                .filter(visit -> visit.getCheckedInAt().isAfter(oldest))
                .toList();
        Map<UUID, String> names = people.namesOf(recent.stream().map(Visit::getRepId).collect(Collectors.toSet()));
        return recent.stream()
                .collect(Collectors.toMap(Visit::getId, visit -> VisitView.of(visit, names.get(visit.getRepId()))));
    }
}
