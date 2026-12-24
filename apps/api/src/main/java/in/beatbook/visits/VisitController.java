package in.beatbook.visits;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import in.beatbook.identity.CurrentUser;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class VisitController {

    private final VisitService visits;
    private final RouteService routes;

    VisitController(VisitService visits, RouteService routes) {
        this.visits = visits;
        this.routes = routes;
    }

    @GetMapping("/route/today")
    @PreAuthorize("hasRole('REP')")
    List<RouteService.Stop> today(@AuthenticationPrincipal Jwt token) {
        return routes.today(CurrentUser.from(token));
    }

    @GetMapping("/visits")
    List<VisitView> latestAt(@RequestParam UUID customerId) {
        return visits.latestAt(customerId);
    }

    @PutMapping("/visits/{id}")
    @PreAuthorize("hasRole('REP')")
    VisitView save(@PathVariable UUID id, @Valid @RequestBody NewVisit details, @AuthenticationPrincipal Jwt token) {
        return visits.save(id, details, CurrentUser.from(token));
    }
}
