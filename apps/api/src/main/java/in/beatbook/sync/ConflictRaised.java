package in.beatbook.sync;

import java.util.UUID;

/** A rep and the office changed the same field, and a manager has to pick. */
public record ConflictRaised(UUID recordId, String recordName, UUID repId) {
}
