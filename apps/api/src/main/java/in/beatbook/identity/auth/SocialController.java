package in.beatbook.identity.auth;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import in.beatbook.identity.auth.SocialService.ClientApp;
import in.beatbook.shared.NotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SocialController {

    /** SHA-256 in base64, without the padding. */
    private static final String CHALLENGE = "[A-Za-z0-9_-]{43}";

    private final SocialService social;
    private final SocialAccounts accounts;

    SocialController(SocialService social, SocialAccounts accounts) {
        this.social = social;
        this.accounts = accounts;
    }

    @GetMapping("/auth/social")
    List<String> providers() {
        return social.providers();
    }

    /** Opened by a browser, which goes on to the provider. */
    @GetMapping("/auth/social/{provider}/start")
    ResponseEntity<Void> start(@PathVariable String provider, @RequestParam String client,
            @RequestParam String challenge) {
        if (!challenge.matches(CHALLENGE)) {
            throw new NotFoundException("That address is not complete");
        }
        ClientApp from = client.equals("app") ? ClientApp.APP : ClientApp.WEB;
        return goTo(social.start(known(provider), from, challenge));
    }

    /** Where the provider sends people back to. */
    @GetMapping("/auth/social/{provider}/done")
    ResponseEntity<Void> done(@PathVariable String provider, @RequestParam(defaultValue = "") String state,
            @RequestParam(required = false) String code) {
        return goTo(social.finish(known(provider), state, code));
    }

    @PostMapping("/auth/social/session")
    SocialService.Outcome session(@Valid @RequestBody Result request) {
        return social.redeem(request.result(), request.verifier());
    }

    @GetMapping("/me/accounts")
    List<SocialAccounts.Connected> connected(@AuthenticationPrincipal Jwt token) {
        return accounts.of(personIn(token));
    }

    @PostMapping("/me/accounts")
    List<SocialAccounts.Connected> connect(@Valid @RequestBody Result request, @AuthenticationPrincipal Jwt token) {
        return social.connect(personIn(token), request.result(), request.verifier());
    }

    @PostMapping("/me/accounts/unknown")
    List<SocialAccounts.Connected> connectUnknown(@Valid @RequestBody Unknown request,
            @AuthenticationPrincipal Jwt token) {
        return social.connectUnknown(personIn(token), request.connect());
    }

    /** The PIN always stays, so nobody can lock themselves out here. */
    @DeleteMapping("/me/accounts/{provider}")
    List<SocialAccounts.Connected> disconnect(@PathVariable String provider, @AuthenticationPrincipal Jwt token) {
        accounts.disconnect(personIn(token), known(provider));
        return accounts.of(personIn(token));
    }

    @ExceptionHandler
    ProblemDetail expired(SocialExpiredException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail shared(SharedPersonException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }

    private static SocialProvider known(String provider) {
        return SocialProvider.of(provider).orElseThrow(() -> new NotFoundException("No such way to sign in"));
    }

    private static UUID personIn(Jwt token) {
        return UUID.fromString(token.getSubject());
    }

    /** These pages must not be kept, because the next one needs another secret. */
    private static ResponseEntity<Void> goTo(URI address) {
        return ResponseEntity.status(HttpStatus.FOUND).location(address)
                .header("Cache-Control", "no-store")
                .header("Referrer-Policy", "no-referrer")
                .build();
    }

    record Unknown(@NotBlank @Size(max = 100) String connect) {
    }

    record Result(@NotBlank @Size(max = 100) String result, @NotBlank @Size(max = 200) String verifier) {
    }
}
