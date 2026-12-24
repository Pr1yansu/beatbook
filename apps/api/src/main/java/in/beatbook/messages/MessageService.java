package in.beatbook.messages;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.shared.ConflictException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MessageService {

    /** WhatsApp only allows free text for a day after the shop last wrote. */
    private static final Duration REPLY_WINDOW = Duration.ofHours(24);

    private final MessageRepository messages;
    private final CustomerDirectory customers;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    MessageService(MessageRepository messages, CustomerDirectory customers, ApplicationEventPublisher events,
            Clock clock) {
        this.messages = messages;
        this.customers = customers;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    Thread with(UUID customerId) {
        customers.requireCustomer(customerId);
        List<MessageView> latest = messages.findTop50ByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(MessageView::of)
                .toList();
        return new Thread(latest, canReplyTo(customerId));
    }

    @Transactional
    MessageView reply(UUID customerId, String text) {
        customers.requireCustomer(customerId);
        if (customers.contact(customerId).isEmpty()) {
            throw new ConflictException("Add a mobile number for this shop first");
        }
        if (!canReplyTo(customerId)) {
            throw new ConflictException("WhatsApp only allows a reply within 24 hours of the shop's last message");
        }
        Message message = messages.save(Message.reply(customerId, text.strip(), clock.instant()));
        events.publishEvent(new MessageQueued());
        return MessageView.of(message);
    }

    private boolean canReplyTo(UUID customerId) {
        return messages.existsByCustomerIdAndDirectionAndCreatedAtAfter(
                customerId, Message.Direction.IN, clock.instant().minus(REPLY_WINDOW));
    }

    record Thread(List<MessageView> messages, boolean canReply) {
    }

    record MessageView(UUID id, Message.Direction direction, String body, Message.Status status, Instant createdAt) {

        static MessageView of(Message message) {
            return new MessageView(message.getId(), message.getDirection(), message.getBody(), message.getStatus(),
                    message.getCreatedAt());
        }
    }
}
