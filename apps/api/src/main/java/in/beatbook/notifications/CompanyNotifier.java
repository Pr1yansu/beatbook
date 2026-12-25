package in.beatbook.notifications;

import java.time.Clock;

import in.beatbook.identity.CompanyAsked;
import in.beatbook.notifications.Notification.Kind;
import in.beatbook.tenancy.TenantContext;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/** Whoever asks for a company belongs to none, so this has to enter the approver's company first. */
@Component
class CompanyNotifier {

    private final NotificationRepository notifications;
    private final TransactionTemplate ownTransaction;
    private final Clock clock;

    CompanyNotifier(NotificationRepository notifications, PlatformTransactionManager transactions, Clock clock) {
        this.notifications = notifications;
        this.ownTransaction = new TransactionTemplate(transactions);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    @TransactionalEventListener
    void companyAsked(CompanyAsked asked) {
        for (var approver : asked.approvers()) {
            try (var ignored = TenantContext.enter(approver.orgId())) {
                ownTransaction.executeWithoutResult(tx -> notifications.save(new Notification(approver.userId(), false,
                        Kind.COMPANY_ASKED, asked.company() + " wants to join", asked.person() + " waits for your approval.",
                        asked.requestId(), clock.instant())));
            }
        }
    }
}
