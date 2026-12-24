package in.beatbook.customers;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customers")
class CustomerController {

    private final CustomerService customers;

    CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping
    CustomerPage search(@RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page) {
        Page<CustomerView> found = customers.search(name, page);
        return new CustomerPage(found.getContent(), found.getTotalElements(), found.hasNext());
    }

    @GetMapping("/{id}")
    CustomerView get(@PathVariable UUID id) {
        return customers.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CustomerView add(@Valid @RequestBody NewCustomer request) {
        return customers.add(request);
    }

    @PutMapping("/{id}")
    CustomerView update(@PathVariable UUID id, @Valid @RequestBody CustomerChanges changes) {
        return customers.update(id, changes);
    }

    record CustomerPage(List<CustomerView> items, long total, boolean hasMore) {
    }
}
