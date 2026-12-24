package in.beatbook.visits;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Phones get the whole week, so tomorrow's route is there even if the phone has no signal in the morning. */
@Component
class RouteStopsOnPhones implements SyncedRecords {

    private final RouteStopRepository stops;

    RouteStopsOnPhones(RouteStopRepository stops) {
        this.stops = stops;
    }

    @Override
    public String type() {
        return "ROUTE_STOP";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        return stops.findAllById(ids).stream()
                .filter(stop -> stop.getRepId().equals(rep.id()))
                .collect(Collectors.toMap(RouteStop::getId, StopView::of));
    }

    record StopView(UUID id, UUID customerId, int weekday, int position) {

        static StopView of(RouteStop stop) {
            return new StopView(stop.getId(), stop.getCustomerId(), stop.getWeekday(), stop.getPosition());
        }
    }
}
