package in.beatbook.identity.people;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PeopleController {

    private final PeopleService people;

    PeopleController(PeopleService people) {
        this.people = people;
    }

    @GetMapping("/me")
    PersonView me(@AuthenticationPrincipal Jwt token) {
        return people.get(UUID.fromString(token.getSubject()));
    }

    @GetMapping("/people")
    @PreAuthorize("hasRole('ADMIN')")
    List<PersonView> list() {
        return people.list();
    }

    @GetMapping("/reps")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    List<PeopleDirectory.Rep> reps() {
        return people.reps();
    }

    /** Someone who left can no longer sign in, but their visits and orders stay. */
    @PutMapping("/people/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    PersonView setActive(@PathVariable UUID id, @Valid @RequestBody Access access,
            @AuthenticationPrincipal Jwt token) {
        return people.setActive(id, access.active(), CurrentUser.from(token));
    }

    @PostMapping("/people")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    PersonView add(@Valid @RequestBody NewPerson request) {
        return people.add(request);
    }

    record Access(@NotNull Boolean active) {
    }
}
