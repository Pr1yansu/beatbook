package in.beatbook.messages;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findTop50ByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    boolean existsByCustomerIdAndDirectionAndCreatedAtAfter(UUID customerId, Message.Direction direction, Instant after);

    Optional<Message> findByProviderId(String providerId);

    /** Skips messages that another copy of the API is sending right now. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select m from Message m where m.id = :id and m.status = in.beatbook.messages.Message.Status.QUEUED")
    Optional<Message> findToSend(UUID id);
}
