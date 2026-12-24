package in.beatbook.orders;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import in.beatbook.identity.CurrentUser;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
class OrderController {

    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    List<OrderView> latestFor(@RequestParam UUID customerId) {
        return orders.latestFor(customerId);
    }

    @GetMapping("/latest")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'OFFICE')")
    List<OrderService.OrderSummary> latest() {
        return orders.latest();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICE')")
    OrderView move(@PathVariable UUID id, @Valid @RequestBody Progress progress) {
        return orders.move(id, progress.status());
    }

    /** The signed-in rep's own orders. */
    @GetMapping("/today")
    @PreAuthorize("hasRole('REP')")
    List<OrderView> today(@AuthenticationPrincipal Jwt token) {
        return orders.placedTodayBy(CurrentUser.from(token));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('REP')")
    OrderView place(@PathVariable UUID id, @Valid @RequestBody NewOrder request, @AuthenticationPrincipal Jwt token) {
        return orders.place(id, request, CurrentUser.from(token));
    }

    record Progress(@NotNull OrderStatus status) {
    }
}
