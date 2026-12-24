package in.beatbook.visits;

import java.util.List;
import java.util.UUID;

import in.beatbook.customers.CustomerDirectory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Where a manager plans each rep's week. Days run from 1 for Monday to 7 for Sunday. */
@RestController
@RequestMapping("/reps/{repId}/route/{weekday}")
@PreAuthorize("hasRole('MANAGER')")
class RoutePlanController {

    private final RouteService routes;

    RoutePlanController(RouteService routes) {
        this.routes = routes;
    }

    @GetMapping
    List<CustomerDirectory.Shop> plan(@PathVariable UUID repId, @PathVariable @Min(1) @Max(7) int weekday) {
        return routes.plan(repId, weekday);
    }

    @PutMapping
    List<CustomerDirectory.Shop> change(@PathVariable UUID repId, @PathVariable @Min(1) @Max(7) int weekday,
            @Valid @RequestBody Plan plan) {
        return routes.changePlan(repId, weekday, plan.customerIds());
    }

    record Plan(@NotNull @Size(max = 60) List<@NotNull UUID> customerIds) {
    }
}
