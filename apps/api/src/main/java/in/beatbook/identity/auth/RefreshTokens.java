package in.beatbook.identity.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.identity.people.Person;
import in.beatbook.shared.Secrets;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Long-lived tokens that keep a phone signed in. Each one works once. */
@Component
class RefreshTokens {

    private final RefreshTokenRepository tokens;
    private final TokenProperties properties;
    private final Clock clock;

    RefreshTokens(RefreshTokenRepository tokens, TokenProperties properties, Clock clock) {
        this.tokens = tokens;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    String startFamily(Person person) {
        return issue(person, UUID.randomUUID());
    }

    @Transactional
    String continueFamily(Person person, UUID familyId) {
        return issue(person, familyId);
    }

    Optional<UUID> organizationOf(String rawToken) {
        return tokens.findOrgIdByTokenHash(Secrets.hash(rawToken));
    }

    /** Returns the token if it may be exchanged. Reusing an old one signs that phone out. */
    @Transactional
    Optional<RefreshToken> redeem(String rawToken) {
        Instant now = clock.instant();
        Optional<RefreshToken> found = tokens.findByTokenHash(Secrets.hash(rawToken));
        if (found.isEmpty() || found.get().isDead(now)) {
            return Optional.empty();
        }

        RefreshToken token = found.get();
        if (token.looksStolen(now)) {
            tokens.revokeFamily(token.getFamilyId());
            return Optional.empty();
        }
        token.use(now);
        return found;
    }

    @Transactional
    void revoke(String rawToken) {
        tokens.findByTokenHash(Secrets.hash(rawToken)).ifPresent(token -> tokens.revokeFamily(token.getFamilyId()));
    }

    private String issue(Person person, UUID familyId) {
        String rawToken = Secrets.create();

        Instant expiresAt = clock.instant().plus(properties.refreshLifetime());
        tokens.save(new RefreshToken(familyId, person.getId(), person.getOrgId(), Secrets.hash(rawToken), expiresAt));
        return rawToken;
    }
}
