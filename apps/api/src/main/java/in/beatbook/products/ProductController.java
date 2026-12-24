package in.beatbook.products;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
class ProductController {

    private final ProductService products;

    ProductController(ProductService products) {
        this.products = products;
    }

    @GetMapping
    List<ProductView> all() {
        return products.all();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    ProductView add(@Valid @RequestBody NewProduct details) {
        return products.add(details);
    }

    @PutMapping("/{id}/price")
    @PreAuthorize("hasRole('ADMIN')")
    ProductView changePrice(@PathVariable UUID id, @Valid @RequestBody Price price) {
        return products.changePrice(id, price.pricePaise());
    }

    /** A delivery from the supplier. */
    @PostMapping("/{id}/deliveries")
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICE')")
    ProductView addStock(@PathVariable UUID id, @Valid @RequestBody Delivery delivery) {
        return products.addStock(id, delivery.quantity());
    }

    record Price(@NotNull(message = "Enter a price") @Positive(message = "Enter a price") @Max(100_000_000)
            Long pricePaise) {
    }

    record Delivery(@NotNull(message = "Enter how many arrived") @Positive(message = "Enter one or more")
            @Max(100_000) Integer quantity) {
    }
}
