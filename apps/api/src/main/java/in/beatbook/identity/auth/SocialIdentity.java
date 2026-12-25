package in.beatbook.identity.auth;

import in.beatbook.identity.companies.CompanyRequests.Account;

/**
 * An account at a provider.
 *
 * @param subject the provider's own number for it, which never changes
 * @param label what its owner knows it by. Only for showing.
 */
record SocialIdentity(SocialProvider provider, String subject, String label) {

    Account account() {
        return new Account(provider.name(), subject, label);
    }
}
