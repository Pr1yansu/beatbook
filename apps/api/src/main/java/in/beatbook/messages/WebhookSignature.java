package in.beatbook.messages;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

/** Meta signs each call with the app's secret. Without this, anyone could write messages into a shop's history. */
@Component
class WebhookSignature {

    private static final String PREFIX = "sha256=";

    private final String secret;

    WebhookSignature(WhatsAppProperties settings) {
        this.secret = settings.appSecret();
    }

    /** Refuses everything while no secret is set. */
    boolean matches(byte[] body, String signature) {
        if (secret == null || secret.isBlank() || signature == null || !signature.startsWith(PREFIX)) {
            return false;
        }
        byte[] expected = (PREFIX + HexFormat.of().formatHex(sign(body))).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] sign(byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(body);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
