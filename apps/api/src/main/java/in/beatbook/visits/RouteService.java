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
import in.beatbook.shared.BusinessDay;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RouteService {

    private final RouteStopRepository stops;
    private final VisitRepository visits;
    private final CustomerDirectory customers;
    private final PeopleDirectory people;
    private final Clock clock;

    RouteService(RouteStopRepository stops, VisitRepository visits, CustomerDirectory customers,
            PeopleDirectory people, Clock clock) {
        this.stops = stops;
        this.visits = visits;
        this.customers = customers;
        this.people = people;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<Stop> today(CurrentUser rep) {
        Instant now = clock.instant();
        int weekday = BusinessDay.of(now).getDayOfWeek().getValue();
        List<UUID> customerIds = stopsOf(rep.id(), weekday).stream()
                .map(RouteStop::getCustomerId)
                .toList();

        Map<UUID, CustomerDirectory.Shop> shops = customers.shops(customerIds);
        Map<UUID, Outcome> done = visits
                .findByRepIdAndCheckedInAtGreaterThanEqualOrderByCheckedInAt(rep.id(), BusinessDay.startOf(now))
                .stream()
                .collect(Collectors.toMap(Visit::getCustomerId, Visit::getOutcome, (earlier, later) -> later));

        return customerIds.stream().map(id -> new Stop(shops.get(id), done.get(id))).toList();
    }

    @Transactional(readOnly = true)
    List<CustomerDirectory.Shop> plan(UUID repId, int weekday) {
        List<UUID> ids = stopsOf(repId, weekday).stream().map(RouteStop::getCustomerId).toList();
        Map<UUID, CustomerDirectory.Shop> shops = customers.shops(ids);
        return ids.stream().map(shops::get).toList();
    }

    /** Replaces the whole day. The rep's phone gets it on its next sync. */
    @Transactional
    List<CustomerDirectory.Shop> changePlan(UUID repId, int weekday, List<UUID> customerIds) {
        if (!people.isActiveRep(repId)) {
            throw new NotFoundException("No such rep");
        }
        if (Set.copyOf(customerIds).size() < customerIds.size()) {
            throw new ConflictException("A shop can be on a day's route only once");
        }
        customerIds.forEach(customers::requireCustomer);
        stops.deleteAllInBatch(stopsOf(repId, weekday));
        for (UUID customerId : customerIds) {
            stops.save(new RouteStop(repId, customerId, weekday, customerIds.indexOf(customerId) + 1));
        }
        stops.flush();
        return plan(repId, weekday);
    }

    private List<RouteStop> stopsOf(UUID repId, int weekday) {
        return stops.findByRepIdAndWeekdayOrderByPosition(repId, (short) weekday);
    }

    /** {@code outcome} is missing until the rep has visited. */
    record Stop(CustomerDirectory.Shop customer, Outcome outcome) {
    }
}
