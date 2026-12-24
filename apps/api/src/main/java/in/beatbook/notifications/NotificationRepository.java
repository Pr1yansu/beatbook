package in.beatbook.notifications;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findTop30ByPersonIdOrderByCreatedAtDesc(UUID personId);

    int countByPersonIdAndReadAtIsNull(UUID personId);

    @Modifying
    @Query("""
            update Notification n set n.readAt = :now
            where n.personId = :personId and n.readAt is null and n.createdAt <= :upTo""")
    void markRead(UUID personId, Instant upTo, Instant now);
}
