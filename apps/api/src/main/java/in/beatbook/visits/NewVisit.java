package in.beatbook.visits;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

record NewVisit(
        @NotNull UUID customerId,
        @NotNull Instant checkedInAt,
        @NotNull(message = "Say what happened") Outcome outcome,
        @Size(max = 1000, message = "Keep the note under 1,000 characters") String note,
        @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @PositiveOrZero Double accuracyMetres) {

    @AssertTrue(message = "Send both latitude and longitude, or neither")
    boolean isLocationComplete() {
        return (latitude == null) == (longitude == null);
    }
}
