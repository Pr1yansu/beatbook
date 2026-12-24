package in.beatbook.leads;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import in.beatbook.shared.IndianMobile;

/** What a person fills in. {@code version} is only needed when changing an existing lead. */
record LeadDetails(
        @NotBlank(message = "Enter the shop name") @Size(max = 200) String name,
        @Pattern(regexp = IndianMobile.PATTERN, message = "Enter a 10-digit mobile number") String phone,
        @NotNull(message = "Enter the expected value") @PositiveOrZero(message = "Enter a value of zero or more")
        @Max(value = 1_000_000_000, message = "That value is too large") Long valueRupees,
        @Size(max = 1000) String note,
        UUID ownerId,
        Long version) {

    LeadDetails tidied() {
        return new LeadDetails(name.strip(), IndianMobile.normalize(phone), valueRupees, note, ownerId, version);
    }
}
