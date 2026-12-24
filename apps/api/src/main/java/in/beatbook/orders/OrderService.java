package in.beatbook.orders;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import in.beatbook.customers.CustomerDirectory;
import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.products.PriceList;
import in.beatbook.shared.BusinessDay;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;
import in.beatbook.shared.PhoneClock;
import in.beatbook.shared.SaveOnce;
import in.beatbook.visits.VisitLookup;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class OrderService {

    private final OrderRepository orders;
    private final CustomerDirectory customers;
    private final PriceList priceList;
    private final VisitLookup visits;
    private final PeopleDirectory people;
    private final SaveOnce saveOnce;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    OrderService(OrderRepository orders, CustomerDirectory customers, PriceList priceList, VisitLookup visits,
            PeopleDirectory people, SaveOnce saveOnce, ApplicationEventPublisher events, Clock clock) {
        this.orders = orders;
        this.customers = customers;
        this.priceList = priceList;
        this.visits = visits;
        this.people = people;
        this.saveOnce = saveOnce;
        this.events = events;
        this.clock = clock;
    }

    /** Sending the same order again returns the one already saved, at the prices it was saved with. */
    @Transactional
    OrderView place(UUID id, NewOrder request, CurrentUser rep) {
        saveOnce.waitForTurn(id);
        SalesOrder order = orders.findById(id).orElseGet(() -> add(id, request, rep));
        if (!order.getRepId().equals(rep.id())) {
            throw new ConflictException("This order was saved by someone else");
        }
        return OrderView.of(order);
    }

    private SalesOrder add(UUID id, NewOrder request, CurrentUser rep) {
        customers.requireCustomer(request.customerId());
        if (request.visitId() != null
                && !visits.wasMadeBy(rep.id(), request.visitId(), request.customerId())) {
            throw new ConflictException("This order does not match the visit it came from");
        }

        Instant now = clock.instant();
        SalesOrder order = orders.saveAndFlush(new SalesOrder(id, request.customerId(), rep.id(), request.visitId(),
                priced(request.lines()), PhoneClock.notAfter(now, request.placedAt()), now));
        // Late, because popular products stay locked from here until the transaction ends.
        priceList.reserve(request.lines().stream()
                .collect(Collectors.toMap(NewOrder.Line::productId, NewOrder.Line::quantity)));
        events.publishEvent(new OrderPlaced(id, order.getCustomerId(), rep.id(), order.getTotalPaise()));
        return order;
    }

    private List<OrderLine> priced(List<NewOrder.Line> requested) {
        Set<UUID> productIds = new HashSet<>();
        for (NewOrder.Line line : requested) {
            if (!productIds.add(line.productId())) {
                throw new ConflictException("The same product is in this order twice");
            }
        }

        Map<UUID, PriceList.Item> items = priceList.onSale(productIds);
        List<OrderLine> lines = new ArrayList<>();
        for (NewOrder.Line line : requested) {
            PriceList.Item item = items.get(line.productId());
            if (item == null) {
                throw new ConflictException("A product in this order is no longer sold. Reload the list and try again.");
            }
            lines.add(new OrderLine(lines.size(), item, line.quantity()));
        }
        return lines;
    }

    /** The latest hundred, from every rep. */
    @Transactional(readOnly = true)
    List<OrderSummary> latest() {
        List<SalesOrder> found = orders.findByIdInOrderByPlacedAtDesc(orders.findLatestIds());
        Map<UUID, CustomerDirectory.Shop> shops =
                customers.shops(found.stream().map(SalesOrder::getCustomerId).collect(Collectors.toSet()));
        Map<UUID, String> reps = people.namesOf(found.stream().map(SalesOrder::getRepId).collect(Collectors.toSet()));
        return found.stream()
                .map(order -> new OrderSummary(OrderView.of(order), shops.get(order.getCustomerId()).name(),
                        reps.get(order.getRepId()), order.getReceivedAt()))
                .toList();
    }

    /** Two people in the office may press the button at once. The second press changes nothing. */
    @Transactional
    OrderView move(UUID id, OrderStatus next) {
        saveOnce.waitForTurn(id);
        SalesOrder order = orders.findById(id).orElseThrow(() -> new NotFoundException("No such order"));
        if (order.getStatus() == next) {
            return OrderView.of(order);
        }
        if (!order.getStatus().canMoveTo(next)) {
            throw new ConflictException("An order is confirmed first, then packed");
        }
        order.moveTo(next);
        events.publishEvent(next == OrderStatus.CONFIRMED
                ? new OrderConfirmed(id, order.getCustomerId(), order.getRepId(), order.getTotalPaise())
                : new OrderPacked(id, order.getCustomerId(), order.getRepId(), order.getTotalPaise()));
        return OrderView.of(order);
    }

    @Transactional(readOnly = true)
    List<OrderView> latestFor(UUID customerId) {
        customers.requireCustomer(customerId);
        return orders.findByIdInOrderByPlacedAtDesc(orders.findLatestIds(customerId)).stream()
                .map(OrderView::of)
                .toList();
    }

    @Transactional(readOnly = true)
    List<OrderView> placedTodayBy(CurrentUser rep) {
        Instant from = BusinessDay.startOf(clock.instant());
        return orders.findByRepIdAndPlacedAtGreaterThanEqualOrderByPlacedAtDesc(rep.id(), from).stream()
                .map(OrderView::of)
                .toList();
    }

    record OrderSummary(@JsonUnwrapped OrderView order, String customerName, String repName, Instant receivedAt) {
    }
}
