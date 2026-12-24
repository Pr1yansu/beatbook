package in.beatbook.identity.auth;

import java.time.Clock;
import java.time.Instant;

import in.beatbook.identity.people.Person;
import in.beatbook.tenancy.TenantFilter;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Short-lived tokens sent with every request. */
@Component
class AccessTokens {

    static final String ROLE_CLAIM = "role";

    private final JwtEncoder encoder;
    private final TokenProperties properties;
    private final Clock clock;

    AccessTokens(JwtEncoder encoder, TokenProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    String issueFor(Person person) {
        Instant now = clock.instant();
        var claims = JwtClaimsSet.builder()
                .subject(person.getId().toString())
                .claim(TenantFilter.ORG_CLAIM, person.getOrgId().toString())
                .claim(ROLE_CLAIM, person.getRole().name())
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessLifetime()))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
