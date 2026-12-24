package in.beatbook.visits;

import java.util.UUID;

/** What other modules may ask about visits. */
public interface VisitLookup {

    boolean wasMadeBy(UUID repId, UUID visitId, UUID customerId);
}
