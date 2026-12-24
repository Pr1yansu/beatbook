package in.beatbook.identity.people;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import in.beatbook.identity.Role;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PersonRepository extends JpaRepository<Person, UUID> {

    List<Person> findAllByOrderByName();

    List<Person> findByRoleAndActiveTrueOrderByName(Role role);

    List<Person> findByRoleInAndActiveTrue(Collection<Role> roles);

    boolean existsByIdAndRoleAndActiveTrue(UUID id, Role role);

    /** Holds the row, so guesses sent at the same moment are still counted one by one. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Person p where p.id = :id")
    Optional<Person> findForLogin(UUID id);
}
