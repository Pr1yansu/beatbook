package in.beatbook.orders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Carries no prices: the server's price list decides them. */
record NewOrder(
        @NotNull UUID customerId,
        UUID visitId,
        @NotNull Instant placedAt,
        @NotEmpty(message = "Add at least one product") @Size(max = 200) List<@Valid @NotNull Line> lines) {

    record Line(
            @NotNull UUID productId,
            @Positive @Max(value = 10_000, message = "That is more than one order can hold") int quantity) {
    }
}
