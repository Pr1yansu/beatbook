package in.beatbook.visits;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.PhoneClock;
import in.beatbook.shared.SaveOnce;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class VisitService implements VisitLookup {

    private final VisitRepository visits;
    private final CustomerDirectory customers;
    private final PeopleDirectory people;
    private final SaveOnce saveOnce;
    private final Clock clock;

    VisitService(VisitRepository visits, CustomerDirectory customers, PeopleDirectory people, SaveOnce saveOnce,
            Clock clock) {
        this.visits = visits;
        this.customers = customers;
        this.people = people;
        this.saveOnce = saveOnce;
        this.clock = clock;
    }

    /** Sending the same visit again returns the one already saved. */
    @Transactional
    VisitView save(UUID id, NewVisit details, CurrentUser rep) {
        saveOnce.waitForTurn(id);
        Visit visit = visits.findById(id).orElseGet(() -> add(id, details, rep));
        if (!visit.getRepId().equals(rep.id())) {
            throw new ConflictException("This visit was saved by someone else");
        }
        return VisitView.of(visit, people.namesOf(Set.of(rep.id())).get(rep.id()));
    }

    private Visit add(UUID id, NewVisit details, CurrentUser rep) {
        customers.requireCustomer(details.customerId());
        Instant now = clock.instant();
        return visits.save(new Visit(id, rep.id(), details, PhoneClock.notAfter(now, details.checkedInAt()), now));
    }

    @Transactional(readOnly = true)
    List<VisitView> latestAt(UUID customerId) {
        customers.requireCustomer(customerId);
        List<Visit> found = visits.findTop20ByCustomerIdOrderByCheckedInAtDesc(customerId);
        Map<UUID, String> names = people.namesOf(found.stream().map(Visit::getRepId).collect(Collectors.toSet()));
        return found.stream().map(visit -> VisitView.of(visit, names.get(visit.getRepId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean wasMadeBy(UUID repId, UUID visitId, UUID customerId) {
        return visits.existsByIdAndRepIdAndCustomerId(visitId, repId, customerId);
    }
}
