package in.beatbook.identity.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.identity.people.Person;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Long-lived tokens that keep a phone signed in. Each one works once. */
@Component
class RefreshTokens {

    private final RefreshTokenRepository tokens;
    private final TokenProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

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
        return tokens.findOrgIdByTokenHash(hash(rawToken));
    }

    /** Returns the token if it may be exchanged. Reusing an old one signs that phone out. */
    @Transactional
    Optional<RefreshToken> redeem(String rawToken) {
        Instant now = clock.instant();
        Optional<RefreshToken> found = tokens.findByTokenHash(hash(rawToken));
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
        tokens.findByTokenHash(hash(rawToken)).ifPresent(token -> tokens.revokeFamily(token.getFamilyId()));
    }

    private String issue(Person person, UUID familyId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant expiresAt = clock.instant().plus(properties.refreshLifetime());
        tokens.save(new RefreshToken(familyId, person.getId(), person.getOrgId(), hash(rawToken), expiresAt));
        return rawToken;
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java runtime has SHA-256", e);
        }
    }
}
