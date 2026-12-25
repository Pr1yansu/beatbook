package in.beatbook.platform;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import in.beatbook.identity.CurrentUser;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PlatformController {

    private final PlatformReport report;
    private final Workspaces workspaces;

    PlatformController(PlatformReport report, Workspaces workspaces) {
        this.report = report;
        this.workspaces = workspaces;
    }

    /** Being an admin is not enough here, because every company has one. The database itself checks who is asking. */
    @GetMapping("/platform/report")
    PlatformReport.Report report(@RequestParam(defaultValue = "30") @Min(7) @Max(90) int days,
            @AuthenticationPrincipal Jwt token) {
        return report.lastDays(days, CurrentUser.from(token).id());
    }

    @GetMapping("/platform/companies")
    List<Workspaces.Workspace> companies(@AuthenticationPrincipal Jwt token) {
        return workspaces.all(CurrentUser.from(token).id());
    }

    @PostMapping("/platform/companies/{id}/pause")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void pause(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        workspaces.pause(id, true, CurrentUser.from(token).id());
    }

    @PostMapping("/platform/companies/{id}/reopen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reopen(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        workspaces.pause(id, false, CurrentUser.from(token).id());
    }
}
