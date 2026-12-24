package in.beatbook.sync;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;

/** One kind of record that phones keep a copy of. */
public interface SyncedRecords {

    /** The name its table's trigger writes to change_log. */
    String type();

    /** The records as this rep may see them. The phone deletes its copy of any that are left out. */
    Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids);
}
