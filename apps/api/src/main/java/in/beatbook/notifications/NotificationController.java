package in.beatbook.notifications;

import java.time.Instant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import in.beatbook.identity.CurrentUser;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Everyone sees their own, whatever their role. */
@RestController
@RequestMapping("/notifications")
class NotificationController {

    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    NotificationService.Latest latest(@AuthenticationPrincipal Jwt token) {
        return notifications.latest(CurrentUser.from(token));
    }

    @PutMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@Valid @RequestBody Seen seen, @AuthenticationPrincipal Jwt token) {
        notifications.markRead(seen.upTo(), CurrentUser.from(token));
    }

    record Seen(@NotNull Instant upTo) {
    }
}
