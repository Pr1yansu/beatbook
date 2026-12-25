package in.beatbook.identity.auth;

import in.beatbook.identity.companies.CompanyRequests;
import in.beatbook.identity.companies.CompanyRequests.Account;
import in.beatbook.identity.companies.NewCompany;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class RegisterService {

    private final CompanyRequests requests;
    private final SocialTickets tickets;
    private final AuthService auth;
    private final TransactionTemplate transaction;

    RegisterService(CompanyRequests requests, SocialTickets tickets, AuthService auth, TransactionTemplate transaction) {
        this.requests = requests;
        this.tickets = tickets;
        this.auth = auth;
        this.transaction = transaction;
    }

    Registered register(NewCompany asked) {
        // In one transaction, so a request that is refused does not use up the ticket.
        var added = transaction.execute(tx -> requests.add(asked, accountIn(asked.connect())));
        return new Registered(added.receipt(), added.open() ? auth.login(asked.phone(), asked.pin(), null) : null);
    }

    private Account accountIn(String connect) {
        if (connect == null) {
            return null;
        }
        return tickets.use(SocialTickets.Kind.CONNECT, connect)
                .orElseThrow(SocialExpiredException::new)
                .identity()
                .account();
    }

    /** @param session only for whoever runs Beatbook. Everybody else waits for their approval. */
    record Registered(String receipt, AuthService.Session session) {
    }
}
