package in.beatbook.visits;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface RouteStopRepository extends JpaRepository<RouteStop, UUID> {

    List<RouteStop> findByRepIdAndWeekdayOrderByPosition(UUID repId, short weekday);
}
