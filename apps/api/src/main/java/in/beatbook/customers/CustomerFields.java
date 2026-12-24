package in.beatbook.customers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.shared.Checked;
import in.beatbook.sync.EditableFields;

import org.springframework.stereotype.Component;

@Component
class CustomerFields implements EditableFields {

    private final CustomerService customers;
    private final Checked checked;

    CustomerFields(CustomerService customers, Checked checked) {
        this.customers = customers;
        this.checked = checked;
    }

    @Override
    public String recordType() {
        return "CUSTOMER";
    }

    @Override
    public Map<String, String> read(UUID id, CurrentUser user) {
        CustomerView customer = customers.get(id);
        Map<String, String> values = new HashMap<>();
        values.put("name", customer.name());
        values.put("ownerName", customer.ownerName());
        values.put("phone", customer.phone());
        values.put("address", customer.address());
        values.put("area", customer.area());
        return values;
    }

    @Override
    public void write(UUID id, Map<String, String> values, CurrentUser user) {
        customers.update(id, checked.valid(new CustomerChanges(values.get("name"), values.get("ownerName"),
                values.get("phone"), values.get("address"), values.get("area"), customers.get(id).version())));
    }
}
