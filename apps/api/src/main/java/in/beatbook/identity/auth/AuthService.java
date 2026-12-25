package in.beatbook.identity.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.identity.Role;
import in.beatbook.identity.people.Person;
import in.beatbook.identity.people.PersonRepository;
import in.beatbook.identity.people.PersonView;
import in.beatbook.shared.IndianMobile;
import in.beatbook.shared.NotFoundException;
import in.beatbook.shared.RefusedException;
import in.beatbook.tenancy.TenantContext;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Login and refresh both start without knowing the organisation. They find it first,
 * enter it, and only then open a transaction, so the usual tenant checks apply.
 */
@Service
class AuthService {

    private final JdbcClient jdbc;
    private final PersonRepository people;
    private final PasswordEncoder pins;
    private final AccessTokens accessTokens;
    private final RefreshTokens refreshTokens;
    private final SocialTickets tickets;
    private final SocialAccounts accounts;
    private final TransactionTemplate transaction;
    private final Clock clock;
    private final String unusedHash;

    AuthService(JdbcClient jdbc, PersonRepository people, PasswordEncoder pins, AccessTokens accessTokens,
            RefreshTokens refreshTokens, SocialTickets tickets, SocialAccounts accounts,
            TransactionTemplate transaction, Clock clock) {
        this.jdbc = jdbc;
        this.people = people;
        this.pins = pins;
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
        this.tickets = tickets;
        this.accounts = accounts;
        this.transaction = transaction;
        this.clock = clock;
        this.unusedHash = pins.encode("0000");
    }

    /** @param connect a ticket for an account from somewhere else that this person wants to use from now on, or null */
    Session login(String phone, String pin, String connect) {
        Optional<LoginMatch> match = jdbc.sql("select user_id, org_id from find_login(:phone)")
                .param("phone", IndianMobile.normalize(phone))
                .query(LoginMatch.class)
                .optional();

        if (match.isEmpty()) {
            // Take as long as a real check, so timing does not reveal which numbers exist.
            pins.matches(pin, unusedHash);
            throw new LoginFailedException();
        }

        // The failed attempt has to be saved, so the transaction returns empty and does not throw.
        try (var ignored = TenantContext.enter(match.get().orgId())) {
            return transaction.execute(status -> checkPin(match.get().userId(), pin, connect))
                    .orElseThrow(LoginFailedException::new);
        }
    }

    /** Lets a visitor look around as somebody of the public demo. Nobody has to know a PIN for that. */
    Session demo(Role role) {
        LoginMatch match = jdbc.sql("select user_id, org_id from find_demo_login(:role)")
                .param("role", role.name())
                .query(LoginMatch.class)
                .optional()
                .orElseThrow(() -> new NotFoundException("There is no demo here"));
        return loginAs(match.userId(), match.orgId());
    }

    /** Somebody who has proved who they are in another way. */
    Session loginAs(UUID userId, UUID orgId) {
        try (var ignored = TenantContext.enter(orgId)) {
            return transaction.execute(status -> people.findById(userId)
                            .filter(Person::isActive)
                            .map(this::start))
                    .orElseThrow(LoginFailedException::new);
        }
    }

    Session refresh(String rawToken) {
        UUID orgId = refreshTokens.organizationOf(rawToken).orElseThrow(LoginFailedException::new);

        try (var ignored = TenantContext.enter(orgId)) {
            return transaction.execute(status -> exchange(rawToken)).orElseThrow(LoginFailedException::new);
        }
    }

    void logout(String rawToken) {
        refreshTokens.revoke(rawToken);
    }

    private Optional<Session> checkPin(UUID userId, String pin, String connect) {
        Instant now = clock.instant();
        Person person = people.findForLogin(userId).orElseThrow();
        boolean pinMatches = pins.matches(pin, person.getPinHash());

        if (person.isLocked(now)) {
            return Optional.empty();
        }
        if (!pinMatches) {
            person.wrongPin(now);
            return Optional.empty();
        }
        person.loggedIn();
        if (connect != null && !accounts.isShared()) {
            // When it has expired they are signed in all the same, and can connect it later.
            tickets.use(SocialTickets.Kind.CONNECT, connect)
                    .ifPresent(ticket -> accounts.connect(person.getId(), ticket.identity()));
        }
        return Optional.of(start(person));
    }

    private Session start(Person person) {
        checkIsOpen(person);
        if (person.isShared()) {
            jdbc.sql("select refresh_demo()").query((row, i) -> i).list();
        }
        return session(person, refreshTokens.startFamily(person));
    }

    private Optional<Session> exchange(String rawToken) {
        return refreshTokens.redeem(rawToken)
                .flatMap(token -> people.findById(token.getUserId())
                        .filter(Person::isActive)
                        .map(person -> {
                            checkIsOpen(person);
                            return session(person, refreshTokens.continueFamily(person, token.getFamilyId()));
                        }));
    }

    /** Throwing takes back that a refresh token was used. So a phone carries on by itself once the company is open again. */
    private static void checkIsOpen(Person person) {
        if (person.isCompanyPaused()) {
            throw new RefusedException(
                    person.getCompany() + " is paused, so nobody can sign in. Nothing is lost. Ask whoever runs Beatbook.");
        }
    }

    private Session session(Person person, String refreshToken) {
        return new Session(accessTokens.issueFor(person), refreshToken, PersonView.of(person));
    }

    record Session(String accessToken, String refreshToken, PersonView user) {
    }

    private record LoginMatch(UUID userId, UUID orgId) {
    }
}
