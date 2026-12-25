package in.beatbook.identity.auth;

import java.net.URI;
import java.time.Duration;

import tools.jackson.databind.JsonNode;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/** Talks to Google, GitHub and Facebook. All three speak OAuth 2, with small differences. */
@Component
class SocialClient {

    private final SocialProperties settings;
    private final RestClient http;

    SocialClient(SocialProperties settings) {
        this.settings = settings;
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(requests).build();
    }

    /** The provider's page where somebody agrees to sign in. */
    URI signInPage(SocialProvider provider, String state, String challenge) {
        var own = settings.providers().get(provider);
        return UriComponentsBuilder.fromUriString(own.page())
                .queryParam("client_id", "{id}")
                .queryParam("redirect_uri", "{back}")
                .queryParam("response_type", "code")
                .queryParam("scope", "{scope}")
                .queryParam("state", "{state}")
                .queryParam("code_challenge", "{challenge}")
                .queryParam("code_challenge_method", "S256")
                .encode()
                .buildAndExpand(own.id(), settings.returnAddress(provider), own.scope(), state, challenge)
                .toUri();
    }

    /** Swaps the code from the provider for the account it belongs to. The provider's token is not kept. */
    SocialIdentity identify(SocialProvider provider, String code, String verifier) {
        var own = settings.providers().get(provider);
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", own.id());
        form.add("client_secret", own.secret());
        form.add("redirect_uri", settings.returnAddress(provider));
        form.add("code", code);
        form.add("code_verifier", verifier);
        JsonNode answer = http.post().uri(URI.create(own.token()))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(form)
                .retrieve()
                .body(JsonNode.class);

        // GitHub answers 200 even when it refuses, so the token itself has to be there.
        String token = answer == null ? "" : answer.path("access_token").asString("");
        if (token.isBlank()) {
            throw new IllegalStateException(provider + " gave no token");
        }
        JsonNode person = http.get().uri(URI.create(own.person()))
                .headers(headers -> headers.setBearerAuth(token))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        if (person == null) {
            throw new IllegalStateException(provider + " gave no person");
        }
        return provider.read(person);
    }
}
