package in.beatbook.identity.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.shared.ConflictException;
import in.beatbook.shared.RefusedException;
import in.beatbook.tenancy.TenantContext;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Which accounts belong to whom. */
@Component
class SocialAccounts {

    private final JdbcClient jdbc;

    SocialAccounts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Works before anybody is signed in, like the search for a phone number. */
    Optional<LoginMatch> findLogin(SocialIdentity who) {
        return jdbc.sql("select user_id, org_id from find_social_login(:provider, :subject)")
                .param("provider", who.provider().name())
                .param("subject", who.subject())
                .query(LoginMatch.class)
                .optional();
    }

    /** Whether everybody knows the PINs of this person's company, as in the public demo. */
    boolean isShared() {
        return jdbc.sql("select shared from organization").query(Boolean.class).single();
    }

    /** Whoever signs in as the same person next would see the account, and could use it. */
    void checkIsPrivate() {
        if (isShared()) {
            throw new RefusedException(
                    "Everybody who tries Beatbook signs in as this person, so no account can be connected here.");
        }
    }

    List<Connected> of(UUID personId) {
        // What was connected to somebody everybody can be stays hidden, because the label is an email address.
        return jdbc.sql("""
                        select a.provider, a.label from social_account a join organization o on o.id = a.org_id
                        where a.user_id = :person and not o.shared
                        order by a.created_at""")
                .param("person", personId)
                .query((row, i) -> new Connected(SocialProvider.valueOf(row.getString("provider")).key(),
                        row.getString("label")))
                .list();
    }

    /** Connecting the same account again changes nothing. */
    @Transactional
    void connect(UUID personId, SocialIdentity who) {
        jdbc.sql("""
                        insert into social_account (id, org_id, user_id, provider, subject, label)
                        values (:id, :org, :person, :provider, :subject, :label)
                        on conflict (provider, subject) do nothing""")
                .param("id", UUID.randomUUID())
                .param("org", TenantContext.current().orElseThrow())
                .param("person", personId)
                .param("provider", who.provider().name())
                .param("subject", who.subject())
                .param("label", who.label())
                .update();

        UUID owner = jdbc.sql("select social_account_owner(:provider, :subject)")
                .param("provider", who.provider().name())
                .param("subject", who.subject())
                .query(UUID.class)
                .single();
        if (!owner.equals(personId)) {
            throw new ConflictException("That account is already connected to somebody else");
        }
    }

    @Transactional
    void disconnect(UUID personId, SocialProvider provider) {
        jdbc.sql("delete from social_account where user_id = :person and provider = :provider")
                .param("person", personId)
                .param("provider", provider.name())
                .update();
    }

    record LoginMatch(UUID userId, UUID orgId) {
    }

    record Connected(String provider, String label) {
    }
}
