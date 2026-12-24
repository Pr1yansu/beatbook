package in.beatbook.leads;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface LeadRepository extends JpaRepository<Lead, UUID> {

    @Query("""
            select l from Lead l
            where l.stage in :openStages or (l.stage = in.beatbook.leads.Stage.WON and l.stageChangedAt > :wonSince)
            order by l.stageChangedAt desc""")
    List<Lead> findBoard(Set<Stage> openStages, Instant wonSince);

    @Query("""
            select l from Lead l
            where l.ownerId = :ownerId
              and (l.stage in :openStages or (l.stage = in.beatbook.leads.Stage.WON and l.stageChangedAt > :wonSince))
            order by l.stageChangedAt desc""")
    List<Lead> findBoardOf(UUID ownerId, Set<Stage> openStages, Instant wonSince);
}
