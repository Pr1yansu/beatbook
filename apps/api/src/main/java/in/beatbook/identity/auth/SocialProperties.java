package in.beatbook.identity.auth;

import java.net.URI;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** @param apiUrl where browsers reach this API, which is not always where the web app reaches it */
@Validated
@ConfigurationProperties("beatbook.social")
record SocialProperties(@NotNull URI apiUrl, @NotNull URI webUrl, @NotNull Map<SocialProvider, @Valid Provider> providers) {

    boolean has(SocialProvider provider) {
        Provider settings = providers.get(provider);
        return settings != null && !settings.id().isBlank() && !settings.secret().isBlank();
    }

    /** The address to enter at the provider. */
    String returnAddress(SocialProvider provider) {
        return apiUrl + "/auth/social/" + provider.key() + "/done";
    }

    record Provider(@DefaultValue("") String id, @DefaultValue("") String secret, @NotNull String page,
            @NotNull String token, @NotNull String person, @DefaultValue("") String scope) {

        /** The secret must not end up in a log. */
        @Override
        public String toString() {
            return "Provider[page=" + page + "]";
        }
    }
}
