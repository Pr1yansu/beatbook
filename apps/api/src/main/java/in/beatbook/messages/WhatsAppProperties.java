package in.beatbook.messages;

import java.time.Duration;

import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The last three come from the Meta app and are only needed with the "meta" provider. */
@Validated
@ConfigurationProperties("beatbook.whatsapp")
record WhatsAppProperties(
        @NotNull Provider provider,
        @NotNull Duration sendEvery,
        boolean pretendReplies,
        String accessToken,
        String appSecret,
        String verifyToken) {

    enum Provider {
        FAKE,
        META
    }
}
