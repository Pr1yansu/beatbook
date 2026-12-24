package in.beatbook.customers;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Page<Customer> findByNameContainingIgnoreCaseOrderByNameAscIdAsc(String name, Pageable page);

    Optional<Customer> findFirstByPhoneOrderByUpdatedAtDesc(String phone);
}
