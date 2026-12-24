package in.beatbook.identity;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What other modules may ask about people. */
public interface PeopleDirectory {

    /** Active reps, by name. */
    List<Rep> reps();

    /** Everyone who still works here in one of these roles. */
    List<UUID> activeWith(Role... roles);

    boolean isActiveRep(UUID personId);

    Map<UUID, String> namesOf(Collection<UUID> personIds);

    record Rep(UUID id, String name, String area) {
    }
}
