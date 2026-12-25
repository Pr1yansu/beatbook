package in.beatbook.mail;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends through Resend's web API, because free hosting blocks the ports that mail normally uses. */
@Component
class Resend implements Mailer {

    private final MailProperties settings;
    private final RestClient http;

    Resend(MailProperties settings) {
        this.settings = settings;
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(requests).build();
    }

    @Override
    public boolean isSetUp() {
        return !settings.key().isBlank();
    }

    @Override
    public void send(Mail mail) {
        http.post().uri(settings.address())
                .headers(headers -> headers.setBearerAuth(settings.key()))
                .header("Idempotency-Key", mail.once())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", settings.from(), "to", List.of(mail.to()), "subject", mail.subject(),
                        "text", mail.text(), "html", mail.html()))
                .retrieve()
                .toBodilessEntity();
    }
}
