package in.beatbook.identity.auth;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import in.beatbook.shared.Secrets;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Remembers one sign-in between its steps. A ticket works once, and only its hash is stored. */
@Component
class SocialTickets {

    private static final Duration AT_THE_PROVIDER = Duration.ofMinutes(10);
    private static final Duration ON_THE_WAY_BACK = Duration.ofMinutes(2);
    private static final Duration TO_TYPE_THE_PIN = Duration.ofMinutes(10);

    private final JdbcClient jdbc;
    private final Clock clock;

    SocialTickets(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Somebody is on their way to the provider. */
    String start(SocialProvider provider, String client, String challenge, String verifier) {
        return save(Kind.START, AT_THE_PROVIDER, new Ticket(provider, client, challenge, verifier, null, null));
    }

    /** They are back, and the web app or the phone can ask who it is. */
    String result(SocialIdentity who, String challenge) {
        return save(Kind.RESULT, ON_THE_WAY_BACK,
                new Ticket(who.provider(), null, challenge, null, who.subject(), who.label()));
    }

    /** The account is not connected to anybody yet. */
    String connect(SocialIdentity who) {
        return save(Kind.CONNECT, TO_TYPE_THE_PIN,
                new Ticket(who.provider(), null, null, null, who.subject(), who.label()));
    }

    Optional<Ticket> use(Kind kind, String raw) {
        return jdbc.sql("""
                        delete from social_ticket where hash = :hash and kind = :kind and expires_at > :now
                        returning provider, client, challenge, verifier, subject, label""")
                .param("hash", Secrets.hash(raw))
                .param("kind", kind.name())
                .param("now", now(Duration.ZERO))
                .query(Ticket.class)
                .optional();
    }

    private String save(Kind kind, Duration lasts, Ticket ticket) {
        jdbc.sql("delete from social_ticket where expires_at <= :now").param("now", now(Duration.ZERO)).update();

        String raw = Secrets.create();
        jdbc.sql("""
                        insert into social_ticket
                            (hash, kind, provider, client, challenge, verifier, subject, label, expires_at)
                        values (:hash, :kind, :provider, :client, :challenge, :verifier, :subject, :label, :expires)""")
                .param("hash", Secrets.hash(raw))
                .param("kind", kind.name())
                .param("provider", ticket.provider().name())
                .param("client", ticket.client())
                .param("challenge", ticket.challenge())
                .param("verifier", ticket.verifier())
                .param("subject", ticket.subject())
                .param("label", ticket.label())
                .param("expires", now(lasts))
                .update();
        return raw;
    }

    private Timestamp now(Duration later) {
        Instant at = clock.instant().plus(later);
        return Timestamp.from(at);
    }

    enum Kind { START, RESULT, CONNECT }

    record Ticket(SocialProvider provider, String client, String challenge, String verifier, String subject,
            String label) {

        SocialIdentity identity() {
            return new SocialIdentity(provider, subject, label);
        }
    }
}
