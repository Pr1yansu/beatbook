package in.beatbook.identity;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/** The person making the request, read from their signed token. */
public record CurrentUser(UUID id, Role role) {

    public static CurrentUser from(Jwt token) {
        return new CurrentUser(UUID.fromString(token.getSubject()), Role.valueOf(token.getClaimAsString("role")));
    }

    public boolean isRep() {
        return role == Role.REP;
    }
}
