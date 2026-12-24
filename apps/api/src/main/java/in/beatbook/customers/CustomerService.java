package in.beatbook.customers;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.shared.ConflictException;
import in.beatbook.shared.IndianMobile;
import in.beatbook.shared.NotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CustomerService implements CustomerDirectory {

    private static final int PAGE_SIZE = 50;

    private final CustomerRepository customers;

    CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    Page<CustomerView> search(String name, int page) {
        return customers.findByNameContainingIgnoreCaseOrderByNameAscIdAsc(name, PageRequest.of(page, PAGE_SIZE))
                .map(CustomerView::of);
    }

    /** Another organisation's customer gives the same answer as one that does not exist. */
    @Transactional(readOnly = true)
    CustomerView get(UUID id) {
        return customers.findById(id).map(CustomerView::of)
                .orElseThrow(() -> new NotFoundException("No such customer"));
    }

    @Override
    @Transactional(readOnly = true)
    public void requireCustomer(UUID id) {
        get(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Shop> shops(Collection<UUID> ids) {
        return customers.findAllById(ids).stream()
                .map(customer -> new Shop(customer.getId(), customer.getName(), customer.getAddress(),
                        customer.getArea()))
                .collect(Collectors.toMap(Shop::id, shop -> shop));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Contact> contact(UUID customerId) {
        return customers.findById(customerId)
                .filter(customer -> customer.getPhone() != null)
                .map(customer -> new Contact(
                        customer.getOwnerName() == null ? customer.getName() : customer.getOwnerName(),
                        customer.getPhone()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findByPhone(String phone) {
        return customers.findFirstByPhoneOrderByUpdatedAtDesc(phone).map(Customer::getId);
    }

    @Transactional
    CustomerView add(NewCustomer request) {
        var customer = new Customer(request.name().strip(), request.ownerName(),
                IndianMobile.normalize(request.phone()), request.address(), request.area());
        return CustomerView.of(customers.saveAndFlush(customer));
    }

    /** The caller says which version they edited, so nobody's change is overwritten unseen. */
    @Transactional
    CustomerView update(UUID id, CustomerChanges changes) {
        Customer customer = customers.findById(id).orElseThrow(() -> new NotFoundException("No such customer"));
        if (customer.getVersion() != changes.version()) {
            throw ConflictException.changedBySomeoneElse();
        }
        customer.update(changes.name().strip(), changes.ownerName(),
                IndianMobile.normalize(changes.phone()), changes.address(), changes.area());
        return CustomerView.of(customers.saveAndFlush(customer));
    }
}
