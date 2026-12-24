package in.beatbook.visits;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface VisitRepository extends JpaRepository<Visit, UUID> {

    List<Visit> findTop20ByCustomerIdOrderByCheckedInAtDesc(UUID customerId);

    List<Visit> findByRepIdAndCheckedInAtGreaterThanEqualOrderByCheckedInAt(UUID repId, Instant from);

    boolean existsByIdAndRepIdAndCustomerId(UUID id, UUID repId, UUID customerId);
}
