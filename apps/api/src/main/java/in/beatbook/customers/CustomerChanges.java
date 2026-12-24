package in.beatbook.customers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import in.beatbook.shared.IndianMobile;

record CustomerChanges(
        @NotBlank(message = "Enter the shop name") @Size(max = 200) String name,
        @Size(max = 100) String ownerName,
        @Pattern(regexp = IndianMobile.PATTERN, message = "Enter a 10-digit mobile number") String phone,
        @Size(max = 300) String address,
        @Size(max = 100) String area,
        @NotNull Long version) {
}
