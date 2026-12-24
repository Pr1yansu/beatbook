package in.beatbook.sync;

import java.util.List;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/conflicts")
@PreAuthorize("hasRole('MANAGER')")
class ConflictController {

    private final ConflictService conflicts;

    ConflictController(ConflictService conflicts) {
        this.conflicts = conflicts;
    }

    @GetMapping
    List<ConflictService.ConflictView> open(@AuthenticationPrincipal Jwt token) {
        return conflicts.open(CurrentUser.from(token));
    }

    @PutMapping("/{id}/choice")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void choose(@PathVariable UUID id, @Valid @RequestBody Choice choice, @AuthenticationPrincipal Jwt token) {
        conflicts.resolve(id, choice.keep() == Side.REP, CurrentUser.from(token));
    }

    record Choice(@NotNull Side keep) {
    }

    enum Side {
        REP,
        OFFICE
    }
}
