package in.beatbook.orders;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.PhoneOperation;

import org.springframework.stereotype.Component;

@Component
class PlaceOrder implements PhoneOperation<NewOrder> {

    private final OrderService orders;

    PlaceOrder(OrderService orders) {
        this.orders = orders;
    }

    @Override
    public String type() {
        return "PLACE_ORDER";
    }

    @Override
    public String recordType() {
        return "ORDER";
    }

    @Override
    public Class<NewOrder> details() {
        return NewOrder.class;
    }

    @Override
    public Result apply(UUID id, NewOrder details, CurrentUser rep) {
        orders.place(id, details, rep);
        return Result.APPLIED;
    }
}
