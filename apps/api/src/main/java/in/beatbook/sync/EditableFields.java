package in.beatbook.sync;

import java.util.Map;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;

/** A kind of record whose fields can be changed offline. Every value is text, and null when empty. */
public interface EditableFields {

    String recordType();

    /** Throws NotFoundException if this person cannot see the record. The map always has a "name". */
    Map<String, String> read(UUID recordId, CurrentUser user);

    /** Throws ConflictException if a value is not allowed. */
    void write(UUID recordId, Map<String, String> values, CurrentUser user);
}
