package in.beatbook.sync;

import java.util.List;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sync")
@PreAuthorize("hasRole('REP')")
class SyncController {

    private final PushService pushes;
    private final PullService pulls;

    SyncController(PushService pushes, PullService pulls) {
        this.pushes = pushes;
        this.pulls = pulls;
    }

    /** Applies operations in the order given. If the call fails halfway, the phone sends all of them again. */
    @PostMapping("/push")
    Pushed push(@Valid @RequestBody Push push, @AuthenticationPrincipal Jwt token) {
        CurrentUser rep = CurrentUser.from(token);
        return new Pushed(push.operations().stream().map(operation -> pushes.apply(operation, rep)).toList());
    }

    @GetMapping("/pull")
    PullService.Pulled pull(@RequestParam(defaultValue = "0") @PositiveOrZero long cursor,
            @AuthenticationPrincipal Jwt token) {
        return pulls.after(cursor, CurrentUser.from(token));
    }

    record Push(@NotNull @Size(max = 100) List<@Valid @NotNull Operation> operations) {
    }

    /** {@code id} names the operation and {@code recordId} what it changes. The phone picks both. */
    record Operation(@NotNull UUID id, @NotNull String type, @NotNull UUID recordId, @NotNull JsonNode details) {
    }

    record Pushed(List<PushService.Answer> answers) {
    }
}
