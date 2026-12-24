package in.beatbook.products;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** What other modules may do with products. */
public interface PriceList {

    /** Leaves out anything that is unknown or no longer sold. */
    Map<UUID, Item> onSale(Collection<UUID> productIds);

    /** Takes these quantities out of stock, or throws a ConflictException and takes nothing. */
    void reserve(Map<UUID, Integer> quantities);

    record Item(UUID productId, String name, long pricePaise) {
    }
}
