package in.beatbook.identity.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One link in a chain of tokens that began with a login. Each refresh uses up a
 * token and adds the next one to the same family.
 */
@Entity
@Table(name = "refresh_token")
class RefreshToken {

    /**
     * Phones lose signal between our reply and their saving it, then retry with the
     * old token. Allow that briefly. Any later reuse is treated as a stolen token.
     */
    private static final Duration RETRY_WINDOW = Duration.ofSeconds(30);

    @Id
    private UUID id;
    private UUID familyId;
    private UUID userId;
    private UUID orgId;
    private String tokenHash;
    private Instant expiresAt;
    private Instant usedAt;
    private boolean revoked;

    protected RefreshToken() {
    }

    RefreshToken(UUID familyId, UUID userId, UUID orgId, String tokenHash, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.familyId = familyId;
        this.userId = userId;
        this.orgId = orgId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    boolean isDead(Instant now) {
        return revoked || !now.isBefore(expiresAt);
    }

    boolean looksStolen(Instant now) {
        return usedAt != null && now.isAfter(usedAt.plus(RETRY_WINDOW));
    }

    void use(Instant now) {
        if (usedAt == null) {
            usedAt = now;
        }
    }

    UUID getFamilyId() {
        return familyId;
    }

    UUID getUserId() {
        return userId;
    }

    UUID getOrgId() {
        return orgId;
    }
}
