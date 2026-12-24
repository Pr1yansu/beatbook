package in.beatbook.orders;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface OrderRepository extends JpaRepository<SalesOrder, UUID> {

    @Query("select o.id from SalesOrder o where o.customerId = :customerId order by o.placedAt desc limit 20")
    List<UUID> findLatestIds(UUID customerId);

    @EntityGraph(attributePaths = "lines")
    List<SalesOrder> findByIdInOrderByPlacedAtDesc(Collection<UUID> ids);

    @Query("select o.id from SalesOrder o order by o.placedAt desc limit 100")
    List<UUID> findLatestIds();

    @EntityGraph(attributePaths = "lines")
    List<SalesOrder> findByRepIdAndPlacedAtGreaterThanEqualOrderByPlacedAtDesc(UUID repId, Instant from);
}
