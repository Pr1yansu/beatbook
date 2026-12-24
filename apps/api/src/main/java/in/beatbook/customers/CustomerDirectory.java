package in.beatbook.customers;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What other modules may ask about customers. */
public interface CustomerDirectory {

    /** Throws NotFoundException if this organisation has no such customer. */
    void requireCustomer(UUID id);

    Map<UUID, Shop> shops(Collection<UUID> ids);

    /** Empty if we have no number for them. */
    Optional<Contact> contact(UUID customerId);

    Optional<UUID> findByPhone(String phone);

    /** {@code name} is the owner if we know it, and otherwise the shop. */
    record Contact(String name, String phone) {
    }

    record Shop(UUID id, String name, String address, String area) {
    }
}
