package in.beatbook.messages;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.tenancy.TenantContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends queued messages in the background, so confirming an order never waits for WhatsApp.
 *
 * <p>If the API stops between sending a message and saving that, the message goes out twice. WhatsApp offers no way
 * to rule that out, and for a shop two confirmations are better than none.
 */
@Component
class MessageSender {

    private static final Logger log = LoggerFactory.getLogger(MessageSender.class);
    private static final int MAX_ATTEMPTS = 5;

    private final JdbcClient jdbc;
    private final MessageRepository messages;
    private final CustomerDirectory customers;
    private final MessagingProvider provider;
    private final TransactionTemplate transaction;
    private final TaskScheduler scheduler;
    private final Clock clock;

    MessageSender(JdbcClient jdbc, MessageRepository messages, CustomerDirectory customers, MessagingProvider provider,
            TransactionTemplate transaction, TaskScheduler scheduler, Clock clock) {
        this.jdbc = jdbc;
        this.messages = messages;
        this.customers = customers;
        this.provider = provider;
        this.transaction = transaction;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    /** Runs once the message is committed, on the scheduler's thread, so the person who caused it does not wait. */
    @TransactionalEventListener
    void sendNow(MessageQueued queued) {
        scheduler.schedule(this::sendQueued, Instant.now());
    }

    /** New messages go out through {@link #sendNow}. This check is for retries, and for messages left by a restart. */
    @Scheduled(fixedDelayString = "${beatbook.whatsapp.send-every}")
    void sendQueued() {
        List<Queued> queued = jdbc.sql("select org_id, message_id from queued_messages(?)")
                .param(Timestamp.from(clock.instant()))
                .query(Queued.class)
                .list();
        for (Queued next : queued) {
            try (var ignored = TenantContext.enter(next.orgId())) {
                transaction.executeWithoutResult(tx -> messages.findToSend(next.messageId()).ifPresent(this::send));
            }
        }
    }

    private void send(Message message) {
        Optional<String> from = jdbc.sql("select phone_number_id from whatsapp_account").query(String.class).optional();
        Optional<CustomerDirectory.Contact> contact = customers.contact(message.getCustomerId());
        if (from.isEmpty() || contact.isEmpty()) {
            message.failed();
            return;
        }
        try {
            message.sent(provider.send(new MessagingProvider.Outgoing(from.get(), contact.get().phone(),
                    message.getBody(), message.getTemplate(), message.getParameters())));
        } catch (RuntimeException e) {
            log.warn("Could not send message {}", message.getId(), e);
            if (message.getAttempts() + 1 >= MAX_ATTEMPTS) {
                message.failed();
            } else {
                // One minute, then two, four and eight.
                message.tryAgainAt(clock.instant().plus(Duration.ofMinutes(1L << message.getAttempts())));
            }
        }
    }

    private record Queued(UUID orgId, UUID messageId) {
    }
}
