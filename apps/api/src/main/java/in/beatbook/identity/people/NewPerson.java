package in.beatbook.identity.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import in.beatbook.identity.Role;
import in.beatbook.shared.IndianMobile;

record NewPerson(
        @NotBlank(message = "Enter a name") @Size(max = 100) String name,
        @NotNull @Pattern(regexp = IndianMobile.PATTERN, message = "Enter a 10-digit mobile number") String phone,
        @NotNull(message = "Choose a role") Role role,
        @Size(max = 100) String area,
        @NotNull @Pattern(regexp = "\\d{4,6}", message = "Use 4 to 6 digits") String pin) {
}
