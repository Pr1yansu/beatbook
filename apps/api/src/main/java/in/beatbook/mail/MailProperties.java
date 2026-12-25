package in.beatbook.mail;

import java.net.URI;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** @param from has to be on a domain that Resend knows is ours. Its own test address only reaches whoever has the key. */
@Validated
@ConfigurationProperties("beatbook.mail")
record MailProperties(@DefaultValue("") String key, @NotBlank String from, @NotNull URI address) {

    /** The key must not end up in a log. */
    @Override
    public String toString() {
        return "MailProperties[from=" + from + "]";
    }
}
