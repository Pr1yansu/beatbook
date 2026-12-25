package in.beatbook.identity.companies;

import in.beatbook.shared.IndianMobile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param connect a ticket for an account they want to sign in with from now on, or null */
public record NewCompany(
        @NotBlank(message = "Enter the name of your company") @Size(max = 100) String company,
        @NotBlank(message = "Enter your name") @Size(max = 100) String name,
        @NotNull @Pattern(regexp = IndianMobile.PATTERN, message = "Enter a 10-digit mobile number") String phone,
        @NotNull @Pattern(regexp = "\\d{4,6}", message = "Use 4 to 6 digits") String pin,
        @Size(max = 100) String connect) {

    /** The PIN must not end up in a log. */
    @Override
    public String toString() {
        return "NewCompany[company=" + company + "]";
    }
}
