package in.beatbook.sync;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;

/**
 * One kind of change a rep can make while offline.
 *
 * <p>{@link #apply} runs in a transaction and at most once for each operation the phone sends. To refuse, it throws a
 * ConflictException or NotFoundException, whose message is shown to the rep.
 */
public interface PhoneOperation<T> {

    String type();

    /** The type of the record this changes, as in {@link SyncedRecords#type}. */
    String recordType();

    Class<T> details();

    Result apply(UUID recordId, T details, CurrentUser rep);

    enum Result {
        APPLIED,
        /** Saved as far as possible. Someone in the office has to decide the rest. */
        NEEDS_OFFICE
    }
}
