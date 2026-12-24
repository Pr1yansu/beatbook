package in.beatbook.messages;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.shared.IndianMobile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores what arrives from WhatsApp. Runs inside the organisation the message was sent to. */
@Service
class Inbox {

    private static final Logger log = LoggerFactory.getLogger(Inbox.class);

    private final JdbcClient jdbc;
    private final MessageRepository messages;
    private final CustomerDirectory customers;
    private final ApplicationEventPublisher events;

    Inbox(JdbcClient jdbc, MessageRepository messages, CustomerDirectory customers, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.messages = messages;
        this.customers = customers;
        this.events = events;
    }

    /** A message that was stored before is left alone, because WhatsApp repeats itself until we answer in time. */
    @Transactional
    void receive(String fromPhone, String providerId, String text, Instant sentAt) {
        Optional<UUID> customerId = customers.findByPhone(IndianMobile.normalize(fromPhone));
        if (customerId.isEmpty()) {
            log.info("Ignored a message from a number that belongs to no customer");
            return;
        }
        int added = jdbc.sql("""
                        insert into message (id, org_id, customer_id, direction, body, status, provider_id, created_at)
                        values (?, current_org(), ?, 'IN', ?, 'RECEIVED', ?, ?)
                        on conflict (org_id, provider_id) do nothing""")
                .params(UUID.randomUUID(), customerId.get(), text, providerId, Timestamp.from(sentAt))
                .update();
        if (added == 1) {
            events.publishEvent(new ShopReplied(customerId.get(), text));
        }
    }

    @Transactional
    void progress(String providerId, Message.Status status) {
        messages.findByProviderId(providerId).ifPresent(message -> message.progress(status));
    }
}
