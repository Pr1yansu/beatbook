package in.beatbook.sync;

import java.util.UUID;

/** A manager has picked. */
public record ConflictSettled(UUID recordId, String recordName, UUID repId, boolean keptRep) {
}
