package in.beatbook.messages;

import java.time.Instant;
import java.util.UUID;

import in.beatbook.tenancy.TenantContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Where WhatsApp reports new messages and deliveries. Open to the internet, so every call must carry a signature. */
@RestController
@RequestMapping("/webhooks/whatsapp")
class WebhookController {

    private final WebhookSignature signature;
    private final WhatsAppProperties settings;
    private final JdbcClient jdbc;
    private final Inbox inbox;
    private final JsonMapper json;

    WebhookController(WebhookSignature signature, WhatsAppProperties settings, JdbcClient jdbc, Inbox inbox,
            JsonMapper json) {
        this.signature = signature;
        this.settings = settings;
        this.jdbc = jdbc;
        this.inbox = inbox;
        this.json = json;
    }

    /** Meta calls this once, when the address is entered in its settings. */
    @GetMapping
    ResponseEntity<String> prove(@RequestParam("hub.verify_token") String token,
            @RequestParam("hub.challenge") String challenge) {
        boolean known = settings.verifyToken() != null && !settings.verifyToken().isBlank()
                && settings.verifyToken().equals(token);
        return known
                ? ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(challenge)
                : ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @PostMapping
    ResponseEntity<Void> receive(@RequestBody byte[] body,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String sentSignature) {
        if (!signature.matches(body, sentSignature)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        for (JsonNode entry : json.readTree(body).path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                read(change.path("value"));
            }
        }
        return ResponseEntity.ok().build();
    }

    private void read(JsonNode value) {
        String numberId = value.at("/metadata/phone_number_id").asString("");
        UUID orgId = jdbc.sql("select find_whatsapp_org(?)").param(numberId).query(UUID.class).optional().orElse(null);
        if (orgId == null) {
            return;
        }
        try (var ignored = TenantContext.enter(orgId)) {
            for (JsonNode message : value.path("messages")) {
                inbox.receive(message.path("from").asString(), message.path("id").asString(), textOf(message),
                        Instant.ofEpochSecond(Long.parseLong(message.path("timestamp").asString())));
            }
            for (JsonNode update : value.path("statuses")) {
                switch (update.path("status").asString()) {
                    case "delivered" -> inbox.progress(update.path("id").asString(), Message.Status.DELIVERED);
                    case "read" -> inbox.progress(update.path("id").asString(), Message.Status.READ);
                    case "failed" -> inbox.progress(update.path("id").asString(), Message.Status.FAILED);
                    default -> {
                        // "sent" tells us nothing new.
                    }
                }
            }
        }
    }

    private static String textOf(JsonNode message) {
        return message.path("type").asString().equals("text")
                ? message.at("/text/body").asString()
                : "Sent something other than text. Open WhatsApp to see it.";
    }
}
