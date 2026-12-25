package in.beatbook.identity.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import in.beatbook.identity.Role;
import in.beatbook.shared.IndianMobile;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    AuthService.Session login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request.phone(), request.pin(), request.connect());
    }

    @PostMapping("/demo")
    AuthService.Session demo(@Valid @RequestBody DemoRequest request) {
        return auth.demo(request.role());
    }

    @PostMapping("/refresh")
    AuthService.Session refresh(@Valid @RequestBody RefreshRequest request) {
        return auth.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest request) {
        auth.logout(request.refreshToken());
    }

    @ExceptionHandler
    ProblemDetail loginFailed(LoginFailedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    record LoginRequest(
            @NotNull @Pattern(regexp = IndianMobile.PATTERN, message = "Enter a 10-digit mobile number") String phone,
            @NotNull @Pattern(regexp = "\\d{4,6}", message = "Use 4 to 6 digits") String pin,
            @Size(max = 100) String connect) {
    }

    record DemoRequest(@NotNull Role role) {
    }

    record RefreshRequest(@NotBlank String refreshToken) {
    }
}
