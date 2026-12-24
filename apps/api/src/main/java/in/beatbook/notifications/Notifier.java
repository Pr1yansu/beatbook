package in.beatbook.notifications;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import in.beatbook.customers.CustomerDirectory;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.identity.Role;
import in.beatbook.leads.LeadGiven;
import in.beatbook.leads.LeadWon;
import in.beatbook.messages.ShopReplied;
import in.beatbook.notifications.Notification.Kind;
import in.beatbook.orders.OrderConfirmed;
import in.beatbook.orders.OrderPacked;
import in.beatbook.orders.OrderPlaced;
import in.beatbook.shared.Rupees;
import in.beatbook.sync.ConflictRaised;
import in.beatbook.sync.ConflictSettled;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Decides who hears about what. Runs in the transaction of the event, so nobody is told about undone work. */
@Component
class Notifier {

    private final NotificationRepository notifications;
    private final PeopleDirectory people;
    private final CustomerDirectory customers;
    private final Clock clock;

    Notifier(NotificationRepository notifications, PeopleDirectory people, CustomerDirectory customers, Clock clock) {
        this.notifications = notifications;
        this.people = people;
        this.customers = customers;
        this.clock = clock;
    }

    @EventListener
    void orderPlaced(OrderPlaced order) {
        tell(people.activeWith(Role.OFFICE, Role.ADMIN), Kind.ORDER_PLACED,
                "New order from " + shopName(order.customerId()),
                "%s took an order for %s.".formatted(personName(order.repId()), Rupees.fromPaise(order.totalPaise())),
                order.customerId());
    }

    @EventListener
    void orderConfirmed(OrderConfirmed order) {
        tellRep(order.repId(), Kind.ORDER_CONFIRMED, shopName(order.customerId()) + ": order confirmed",
                "The office confirmed the order for %s.".formatted(Rupees.fromPaise(order.totalPaise())),
                order.customerId());
    }

    @EventListener
    void orderPacked(OrderPacked order) {
        tellRep(order.repId(), Kind.ORDER_PACKED, shopName(order.customerId()) + ": order packed",
                "The order for %s is ready to go.".formatted(Rupees.fromPaise(order.totalPaise())),
                order.customerId());
    }

    @EventListener
    void shopReplied(ShopReplied reply) {
        tell(people.activeWith(Role.OFFICE), Kind.SHOP_REPLIED, shopName(reply.customerId()) + " replied on WhatsApp",
                reply.text(), reply.customerId());
    }

    @EventListener
    void leadGiven(LeadGiven lead) {
        tellRep(lead.ownerId(), Kind.LEAD_GIVEN, "New lead: " + lead.name(),
                "%s gave you this lead.".formatted(personName(lead.byId())), lead.leadId());
    }

    @EventListener
    void leadWon(LeadWon lead) {
        List<UUID> others = people.activeWith(Role.MANAGER).stream().filter(id -> !id.equals(lead.byId())).toList();
        tell(others, Kind.LEAD_WON, lead.name() + " is now a customer",
                "%s won this lead.".formatted(personName(lead.ownerId())), lead.leadId());
    }

    @EventListener
    void conflictRaised(ConflictRaised conflict) {
        tell(people.activeWith(Role.MANAGER), Kind.CONFLICT_RAISED, conflict.recordName() + " needs your choice",
                "%s and the office changed the same thing.".formatted(personName(conflict.repId())),
                conflict.recordId());
    }

    @EventListener
    void conflictSettled(ConflictSettled conflict) {
        tellRep(conflict.repId(), Kind.CONFLICT_SETTLED, conflict.recordName() + " is settled",
                conflict.keptRep() ? "Your version was kept." : "The office version was kept.", conflict.recordId());
    }

    private void tell(Collection<UUID> personIds, Kind kind, String title, String body, UUID recordId) {
        notifications.saveAll(personIds.stream()
                .map(id -> new Notification(id, false, kind, title, body, recordId, clock.instant()))
                .toList());
    }

    private void tellRep(UUID repId, Kind kind, String title, String body, UUID recordId) {
        notifications.save(new Notification(repId, true, kind, title, body, recordId, clock.instant()));
    }

    private String shopName(UUID customerId) {
        return customers.shops(Set.of(customerId)).get(customerId).name();
    }

    private String personName(UUID personId) {
        return people.namesOf(Set.of(personId)).get(personId);
    }
}
