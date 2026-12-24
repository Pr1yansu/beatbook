package in.beatbook.products;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

record NewProduct(
        @NotBlank(message = "Enter a name") @Size(max = 100) String name,
        @NotBlank(message = "Enter the pack size") @Size(max = 50) String pack,
        @NotNull(message = "Choose a category") Category category,
        @NotNull(message = "Enter a price") @Positive(message = "Enter a price") @Max(100_000_000) Long pricePaise,
        @NotNull(message = "Enter how many you have") @PositiveOrZero(message = "Enter zero or more")
        @Max(1_000_000) Integer stock) {
}
