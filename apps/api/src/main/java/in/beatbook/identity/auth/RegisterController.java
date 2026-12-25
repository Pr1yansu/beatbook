package in.beatbook.identity.auth;

import in.beatbook.identity.companies.CompanyRequests;
import in.beatbook.identity.companies.NewCompany;
import in.beatbook.shared.NotFoundException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For companies that are new here. Their own people are added by their admin, see PeopleController. */
@RestController
@RequestMapping("/auth/register")
class RegisterController {

    private final RegisterService register;
    private final CompanyRequests requests;

    RegisterController(RegisterService register, CompanyRequests requests) {
        this.register = register;
        this.requests = requests;
    }

    @PostMapping
    RegisterService.Registered register(@Valid @RequestBody NewCompany request) {
        return register.register(request);
    }

    /** Not a GET, so the receipt never ends up in an address. */
    @PostMapping("/progress")
    CompanyRequests.Progress progress(@Valid @RequestBody Receipt request) {
        return requests.progress(request.receipt())
                .orElseThrow(() -> new NotFoundException("Nobody asked for this company, or it was long ago"));
    }

    @ExceptionHandler
    ProblemDetail expired(SocialExpiredException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, e.getMessage());
    }

    record Receipt(@NotBlank @Size(max = 100) String receipt) {
    }
}
