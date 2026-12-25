package in.beatbook.identity.companies;

import java.util.List;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Every company has an admin, so a role says nothing here. The requests themselves check who is asking. */
@RestController
@RequestMapping("/platform/requests")
class CompanyRequestController {

    private final CompanyRequests requests;

    CompanyRequestController(CompanyRequests requests) {
        this.requests = requests;
    }

    @GetMapping
    List<CompanyRequests.Request> all(@AuthenticationPrincipal Jwt token) {
        return requests.all(CurrentUser.from(token).id());
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        requests.approve(id, CurrentUser.from(token).id());
    }

    @PostMapping("/{id}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decline(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        requests.decline(id, CurrentUser.from(token).id());
    }
}
