package in.beatbook.leads;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import in.beatbook.identity.CurrentUser;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/leads")
class LeadController {

    private static final String CAN_VIEW = "hasAnyRole('ADMIN', 'MANAGER', 'REP')";
    private static final String CAN_CHANGE = "hasAnyRole('MANAGER', 'REP')";

    private final LeadService leads;

    LeadController(LeadService leads) {
        this.leads = leads;
    }

    /** Open leads, plus those won in the last 30 days. */
    @GetMapping
    @PreAuthorize(CAN_VIEW)
    List<LeadView> board(@AuthenticationPrincipal Jwt token) {
        return leads.board(CurrentUser.from(token));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize(CAN_VIEW)
    List<LeadService.HistoryEntry> history(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return leads.history(id, CurrentUser.from(token));
    }

    @PostMapping
    @PreAuthorize(CAN_CHANGE)
    @ResponseStatus(HttpStatus.CREATED)
    LeadView add(@Valid @RequestBody LeadDetails details, @AuthenticationPrincipal Jwt token) {
        return leads.add(UUID.randomUUID(), details, CurrentUser.from(token));
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_CHANGE)
    LeadView update(@PathVariable UUID id, @Valid @RequestBody LeadDetails details,
            @AuthenticationPrincipal Jwt token) {
        return leads.update(id, details, CurrentUser.from(token));
    }

    @PutMapping("/{id}/stage")
    @PreAuthorize(CAN_CHANGE)
    LeadView move(@PathVariable UUID id, @Valid @RequestBody Move move, @AuthenticationPrincipal Jwt token) {
        return leads.move(id, move.stage(), move.version(), CurrentUser.from(token));
    }

    record Move(@NotNull Stage stage, @NotNull Long version) {
    }
}
