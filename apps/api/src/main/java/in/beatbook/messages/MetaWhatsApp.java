package in.beatbook.messages;

import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends through Meta's WhatsApp Cloud API. */
@Component
@ConditionalOnProperty(name = "beatbook.whatsapp.provider", havingValue = "meta")
class MetaWhatsApp implements MessagingProvider {

    private static final String INDIA = "91";

    private final RestClient http;

    MetaWhatsApp(WhatsAppProperties settings) {
        this.http = RestClient.builder().baseUrl("https://graph.facebook.com/v24.0")
                .defaultHeaders(headers -> headers.setBearerAuth(settings.accessToken()))
                .build();
    }

    @Override
    public String send(Outgoing message) {
        JsonNode reply = http.post()
                .uri("/{number}/messages", message.fromNumberId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(bodyFor(message))
                .retrieve()
                .body(JsonNode.class);
        return reply.at("/messages/0/id").asString();
    }

    static Map<String, Object> bodyFor(Outgoing message) {
        String to = INDIA + message.toPhone();
        if (message.template() == null) {
            return Map.of("messaging_product", "whatsapp", "to", to, "type", "text",
                    "text", Map.of("body", message.body()));
        }
        List<Map<String, String>> parameters = message.parameters().stream()
                .map(value -> Map.of("type", "text", "text", value))
                .toList();
        return Map.of("messaging_product", "whatsapp", "to", to, "type", "template",
                "template", Map.of(
                        "name", message.template(),
                        "language", Map.of("code", "en"),
                        "components", List.of(Map.of("type", "body", "parameters", parameters))));
    }
}
