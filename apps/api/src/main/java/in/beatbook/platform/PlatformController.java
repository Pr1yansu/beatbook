package in.beatbook.platform;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import in.beatbook.identity.CurrentUser;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PlatformController {

    private final PlatformReport report;

    PlatformController(PlatformReport report) {
        this.report = report;
    }

    /** Being an admin is not enough, because every company has one. The report itself checks who is asking. */
    @GetMapping("/platform/report")
    PlatformReport.Report report(@RequestParam(defaultValue = "30") @Min(7) @Max(90) int days,
            @AuthenticationPrincipal Jwt token) {
        return report.lastDays(days, CurrentUser.from(token).id());
    }
}
