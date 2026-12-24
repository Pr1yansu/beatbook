package in.beatbook.sync;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface ConflictRepository extends JpaRepository<Conflict, UUID> {

    List<Conflict> findByResolvedAtIsNullOrderByCreatedAt();

    Optional<Conflict> findByRecordTypeAndRecordIdAndFieldAndRepIdAndResolvedAtIsNull(
            String recordType, UUID recordId, String field, UUID repId);

    /** Two managers may answer at once. The second waits, then finds it already settled. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conflict c where c.id = :id")
    Optional<Conflict> findAndLock(UUID id);
}
