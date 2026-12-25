package in.beatbook.identity.companies;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The company of whoever is signed in. */
@RestController
class CompanyController {

    private final OwnCompany company;

    CompanyController(OwnCompany company) {
        this.company = company;
    }

    @PutMapping("/company")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void rename(@Valid @RequestBody NewName request) {
        company.rename(request.name());
    }

    record NewName(@NotBlank(message = "Enter the name of your company") @Size(max = 100, message = "Use up to 100 characters") String name) {
    }
}
