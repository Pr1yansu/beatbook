package in.beatbook.identity.auth;

import java.time.Duration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("beatbook.tokens")
record TokenProperties(
        @NotNull @Size(min = 32, message = "must be at least 32 characters") String secret,
        @NotNull Duration accessLifetime,
        @NotNull Duration refreshLifetime) {
}
