package in.beatbook.customers;

import java.util.UUID;

record CustomerView(UUID id, String name, String ownerName, String phone, String address, String area, long version) {

    static CustomerView of(Customer customer) {
        return new CustomerView(customer.getId(), customer.getName(), customer.getOwnerName(), customer.getPhone(),
                customer.getAddress(), customer.getArea(), customer.getVersion());
    }
}
