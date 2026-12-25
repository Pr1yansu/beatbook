package in.beatbook.identity.auth;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import tools.jackson.databind.JsonNode;

/** Whose accounts people can sign in with, and how each of them describes a person. */
enum SocialProvider {

    GOOGLE("sub", "email"),
    GITHUB("id", "login"),
    FACEBOOK("id", "name");

    private final String subjectField;
    private final String labelField;

    SocialProvider(String subjectField, String labelField) {
        this.subjectField = subjectField;
        this.labelField = labelField;
    }

    /** The way it is written in addresses and settings. */
    String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<SocialProvider> of(String key) {
        return Stream.of(values()).filter(provider -> provider.key().equals(key)).findFirst();
    }

    SocialIdentity read(JsonNode person) {
        String subject = person.path(subjectField).asString("");
        if (subject.isBlank()) {
            throw new IllegalStateException(this + " did not say who signed in");
        }
        return new SocialIdentity(this, subject, isSure(person) ? person.path(labelField).asString(name()) : name());
    }

    /** Google also passes on addresses it has not checked. Those could be anybody's, even the owner's. */
    private boolean isSure(JsonNode person) {
        return this != GOOGLE || person.path("email_verified").asBoolean(false);
    }
}
