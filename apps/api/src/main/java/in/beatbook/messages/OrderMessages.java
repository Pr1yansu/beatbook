package in.beatbook.messages;

import java.time.Clock;
import java.util.List;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.orders.OrderConfirmed;
import in.beatbook.shared.Rupees;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Tells the shop about its order. Queued in the same transaction, so a confirmed order always has its message. */
@Component
class OrderMessages {

    private final MessageRepository messages;
    private final CustomerDirectory customers;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    OrderMessages(MessageRepository messages, CustomerDirectory customers, ApplicationEventPublisher events,
            Clock clock) {
        this.messages = messages;
        this.customers = customers;
        this.events = events;
        this.clock = clock;
    }

    @EventListener
    void orderConfirmed(OrderConfirmed order) {
        customers.contact(order.customerId()).ifPresent(contact -> {
            String total = Rupees.fromPaise(order.totalPaise());
            messages.save(Message.fromTemplate(order.customerId(), "order_confirmed", List.of(contact.name(), total),
                    "%s ji, your order for %s is confirmed.".formatted(contact.name(), total), clock.instant()));
            events.publishEvent(new MessageQueued());
        });
    }
}
