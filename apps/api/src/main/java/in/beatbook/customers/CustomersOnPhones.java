package in.beatbook.customers;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class CustomersOnPhones implements SyncedRecords {

    private final CustomerRepository customers;

    CustomersOnPhones(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public String type() {
        return "CUSTOMER";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        return customers.findAllById(ids).stream()
                .collect(Collectors.toMap(Customer::getId, CustomerView::of));
    }
}
