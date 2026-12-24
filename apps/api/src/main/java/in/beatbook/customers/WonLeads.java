package in.beatbook.customers;

import in.beatbook.leads.LeadWon;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** A won lead becomes a customer, in the same transaction that marks it won. */
@Component
class WonLeads {

    private final CustomerRepository customers;

    WonLeads(CustomerRepository customers) {
        this.customers = customers;
    }

    @EventListener
    void addCustomer(LeadWon lead) {
        customers.save(new Customer(lead.name(), null, lead.phone(), null, null));
    }
}
