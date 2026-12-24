package in.beatbook.visits;

import java.time.Instant;
import java.util.UUID;

record VisitView(UUID id, UUID customerId, UUID repId, String repName, Instant checkedInAt, Outcome outcome, String note) {

    static VisitView of(Visit visit, String repName) {
        return new VisitView(visit.getId(), visit.getCustomerId(), visit.getRepId(), repName, visit.getCheckedInAt(),
                visit.getOutcome(), visit.getNote());
    }
}
