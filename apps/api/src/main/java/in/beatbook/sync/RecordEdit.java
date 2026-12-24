package in.beatbook.sync;

import java.util.Map;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** The fields a rep changed. Saying what each one was before lets the server see whether the office changed it too. */
public record RecordEdit(@NotEmpty Map<String, @NotNull Change> fields) {

    public record Change(String from, String to) {
    }
}
