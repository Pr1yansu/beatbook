package in.beatbook.identity.companies;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.identity.CompanyAsked;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.IndianMobile;
import in.beatbook.shared.Secrets;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Companies that want to open. The database decides who may approve one and makes the company itself, because this
 * application can't write into a company that nobody is signed in to. See V14__company_requests.sql.
 */
@Component
public class CompanyRequests {

    /** Every request is a mail to the owner, so nobody may cause hundreds of them. */
    private static final int MOST_PER_DAY = 20;

    private final JdbcClient jdbc;
    private final PasswordEncoder pins;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    CompanyRequests(JdbcClient jdbc, PasswordEncoder pins, ApplicationEventPublisher events, Clock clock) {
        this.jdbc = jdbc;
        this.pins = pins;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Doesn't say when the number is in use already, or anybody could find out who has an account. The approver sees it.
     *
     * @param account the one they registered with, or null
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Added add(NewCompany asked, Account account) {
        Instant now = clock.instant();
        long today = jdbc.sql("select count(*) from company_request where status = 'WAITING' and created_at > :since")
                .param("since", Timestamp.from(now.minus(Duration.ofDays(1))))
                .query(Long.class)
                .single();
        if (today >= MOST_PER_DAY) {
            throw new ConflictException("Too many companies are waiting right now. Try again tomorrow.");
        }

        UUID id = UUID.randomUUID();
        String receipt = Secrets.create();
        jdbc.sql("""
                        insert into company_request (id, company, person, phone, pin_hash, provider, subject, label,
                                                     receipt_hash, created_at)
                        values (:id, :company, :person, :phone, :pin, :provider, :subject, :label, :receipt, :now)""")
                .param("id", id)
                .param("company", asked.company().strip())
                .param("person", asked.name().strip())
                .param("phone", IndianMobile.normalize(asked.phone()))
                .param("pin", pins.encode(asked.pin()))
                .param("provider", account == null ? null : account.provider())
                .param("subject", account == null ? null : account.subject())
                .param("label", account == null ? null : account.label())
                .param("receipt", Secrets.hash(receipt))
                .param("now", Timestamp.from(now))
                .update();

        boolean isOwners = opens("select open_owners_company(:request) is not null", id, null);
        if (!isOwners) {
            events.publishEvent(new CompanyAsked(id, asked.company().strip(), asked.name().strip(), approvers()));
        }
        return new Added(receipt, isOwners);
    }

    /** What has become of a request, for whoever holds its receipt. */
    @Transactional(readOnly = true)
    public Optional<Progress> progress(String receipt) {
        return jdbc.sql("select company, status, provider from company_request where receipt_hash = :receipt")
                .param("receipt", Secrets.hash(receipt))
                .query(Progress.class)
                .optional();
    }

    /** Somebody came back with the account they registered with, maybe on another computer. The old receipt ends. */
    @Transactional
    public Optional<String> newReceipt(Account account) {
        String receipt = Secrets.create();
        int found = jdbc.sql("""
                        update company_request set receipt_hash = :receipt
                        where id = (select id from company_request
                                    where provider = :provider and subject = :subject and status = 'WAITING'
                                    order by created_at desc limit 1)""")
                .param("receipt", Secrets.hash(receipt))
                .param("provider", account.provider())
                .param("subject", account.subject())
                .update();
        return found == 0 ? Optional.empty() : Optional.of(receipt);
    }

    /** The ones that wait, longest first, and below them what was decided. */
    @Transactional(readOnly = true)
    List<Request> all(UUID asking) {
        if (!jdbc.sql("select approves_companies(:asking)").param("asking", asking).query(Boolean.class).single()) {
            throw notAllowed();
        }
        return jdbc.sql("""
                        select id, company, person, phone, provider, label, status, created_at, decided_at,
                               status = 'WAITING' and exists (select from find_login(phone)) as phone_taken
                        from company_request
                        order by status = 'WAITING' desc, decided_at desc, created_at
                        limit 60""")
                .query(Request.class)
                .list();
    }

    @Transactional
    void approve(UUID request, UUID asking) {
        if (!opens("select approve_company(:asking, :request) is not null", request, asking)) {
            throw decided(asking);
        }
    }

    @Transactional
    void decline(UUID request, UUID asking) {
        if (!opens("select decline_company(:asking, :request) is not null", request, asking)) {
            throw decided(asking);
        }
    }

    @Transactional(readOnly = true)
    List<Request> withoutMail() {
        return jdbc.sql("""
                        select id, company, person, phone, provider, label, status, created_at, decided_at,
                               false as phone_taken
                        from company_request where status = 'WAITING' and mailed_at is null order by created_at""")
                .query(Request.class)
                .list();
    }

    @Transactional
    void mailed(UUID request) {
        jdbc.sql("update company_request set mailed_at = :now where id = :id")
                .param("now", Timestamp.from(clock.instant()))
                .param("id", request)
                .update();
    }

    private boolean opens(String question, UUID request, UUID asking) {
        try {
            var call = jdbc.sql(question).param("request", request);
            return (asking == null ? call : call.param("asking", asking)).query(Boolean.class).single();
        } catch (DuplicateKeyException e) {
            throw new ConflictException("That mobile number already belongs to somebody in Beatbook");
        }
    }

    private List<CompanyAsked.Approver> approvers() {
        return jdbc.sql("select user_id, org_id from company_approvers()").query(CompanyAsked.Approver.class).list();
    }

    /** The database only says that nothing happened. This finds out why. */
    private RuntimeException decided(UUID asking) {
        boolean may = jdbc.sql("select approves_companies(:asking)").param("asking", asking).query(Boolean.class).single();
        return may ? new ConflictException("That request was already decided") : notAllowed();
    }

    private static AccessDeniedException notAllowed() {
        return new AccessDeniedException("Only whoever runs Beatbook decides about companies");
    }

    /** An account at Google, GitHub or Facebook that has proved to be theirs. */
    public record Account(String provider, String subject, String label) {
    }

    /** @param open it needed no approval, because it is the owner's own company */
    public record Added(String receipt, boolean open) {
    }

    public record Progress(String company, Status status, String provider) {
    }

    record Request(UUID id, String company, String person, String phone, String provider, String label, Status status,
            Instant createdAt, Instant decidedAt, boolean phoneTaken) {
    }

    public enum Status { WAITING, APPROVED, DECLINED }
}
