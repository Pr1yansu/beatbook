package in.beatbook.identity.auth;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import in.beatbook.identity.auth.SocialTickets.Kind;
import in.beatbook.identity.auth.SocialTickets.Ticket;
import in.beatbook.identity.companies.CompanyRequests;
import in.beatbook.shared.NotFoundException;
import in.beatbook.shared.Secrets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Signing in with an account from somewhere else, for the web app and the phone alike.
 *
 * <p>Both start with a secret of their own and show only its hash. The browser comes back with a result
 * that is worth nothing without that secret, so nobody can use it who sees the address.
 */
@Service
class SocialService {

    private static final Logger log = LoggerFactory.getLogger(SocialService.class);
    private static final String PHONE_APP = "app.beatbook.rep://signed-in";

    private final SocialProperties settings;
    private final SocialClient client;
    private final SocialTickets tickets;
    private final SocialAccounts accounts;
    private final AuthService auth;
    private final CompanyRequests requests;

    SocialService(SocialProperties settings, SocialClient client, SocialTickets tickets, SocialAccounts accounts,
            AuthService auth, CompanyRequests requests) {
        this.settings = settings;
        this.client = client;
        this.tickets = tickets;
        this.accounts = accounts;
        this.auth = auth;
        this.requests = requests;
    }

    /** Only the ones that have been set up. */
    List<String> providers() {
        return Stream.of(SocialProvider.values()).filter(settings::has).map(SocialProvider::key).toList();
    }

    URI start(SocialProvider provider, ClientApp from, String challenge) {
        if (!settings.has(provider)) {
            throw new NotFoundException("This way to sign in is not set up");
        }
        String verifier = Secrets.create();
        String state = tickets.start(provider, from.name(), challenge, verifier);
        return client.signInPage(provider, state, Secrets.challengeOf(verifier));
    }

    /** The provider has sent somebody back. Whatever happened, they have to get to where they came from. */
    URI finish(SocialProvider provider, String state, String code) {
        Optional<Ticket> started = tickets.use(Kind.START, state).filter(ticket -> ticket.provider() == provider);
        if (started.isEmpty()) {
            return backTo(ClientApp.WEB, "problem", "expired");
        }
        ClientApp from = ClientApp.valueOf(started.get().client());
        if (code == null) {
            return backTo(from, "problem", "cancelled");
        }
        try {
            SocialIdentity who = client.identify(provider, code, started.get().verifier());
            return backTo(from, "result", tickets.result(who, started.get().challenge()));
        } catch (RuntimeException e) {
            // The message can hold what the provider answered, but never the secret or a token.
            log.warn("Could not sign in with {}: {}", provider, e.getMessage());
            return backTo(from, "problem", "failed");
        }
    }

    Outcome redeem(String result, String verifier) {
        SocialIdentity who = identityOf(result, verifier);
        return accounts.findLogin(who)
                .map(match -> new Outcome(auth.loginAs(match.userId(), match.orgId()), null, null))
                .orElseGet(() -> new Outcome(null,
                        new Unknown(tickets.connect(who), who.provider().key(), who.label()),
                        requests.newReceipt(who.account()).orElse(null)));
    }

    List<SocialAccounts.Connected> connect(UUID personId, String result, String verifier) {
        accounts.checkIsPrivate();
        accounts.connect(personId, identityOf(result, verifier));
        return accounts.of(personId);
    }

    /** For somebody who was signed in already when their account turned out to be new. */
    List<SocialAccounts.Connected> connectUnknown(UUID personId, String connect) {
        accounts.checkIsPrivate();
        SocialIdentity who = tickets.use(Kind.CONNECT, connect)
                .map(Ticket::identity)
                .orElseThrow(SocialExpiredException::new);
        accounts.connect(personId, who);
        return accounts.of(personId);
    }

    private SocialIdentity identityOf(String result, String verifier) {
        return tickets.use(Kind.RESULT, result)
                .filter(ticket -> ticket.challenge().equals(Secrets.challengeOf(verifier)))
                .map(Ticket::identity)
                .orElseThrow(SocialExpiredException::new);
    }

    private URI backTo(ClientApp from, String name, String value) {
        String page = from == ClientApp.WEB ? settings.webUrl() + "/api/session/social/done" : PHONE_APP;
        return UriComponentsBuilder.fromUriString(page).queryParam(name, value).build().toUri();
    }

    enum ClientApp { WEB, APP }

    /**
     * Either somebody is signed in, or the account is new here and has to be connected first.
     *
     * @param receipt when a company that was registered with this account still waits for its approval
     */
    record Outcome(AuthService.Session session, Unknown unknown, String receipt) {
    }

    record Unknown(String connect, String provider, String label) {
    }
}
