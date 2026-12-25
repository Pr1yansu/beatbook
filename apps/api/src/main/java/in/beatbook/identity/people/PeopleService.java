package in.beatbook.identity.people;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.identity.Role;
import in.beatbook.identity.companies.OwnCompany;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.IndianMobile;
import in.beatbook.shared.NotFoundException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PeopleService implements PeopleDirectory {

    private final PersonRepository people;
    private final PasswordEncoder pins;
    private final OwnCompany company;
    private final Clock clock;

    PeopleService(PersonRepository people, PasswordEncoder pins, OwnCompany company, Clock clock) {
        this.people = people;
        this.pins = pins;
        this.company = company;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<PersonView> list() {
        return people.findAllByOrderByName().stream().map(PersonView::of).toList();
    }

    @Transactional(readOnly = true)
    PersonView get(UUID id) {
        return people.findById(id).map(PersonView::of)
                .orElseThrow(() -> new NotFoundException("No such person"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Rep> reps() {
        return people.findByRoleAndActiveTrueOrderByName(Role.REP).stream()
                .map(person -> new Rep(person.getId(), person.getName(), person.getArea()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> activeWith(Role... roles) {
        return people.findByRoleInAndActiveTrue(List.of(roles)).stream().map(Person::getId).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveRep(UUID personId) {
        return people.existsByIdAndRoleAndActiveTrue(personId, Role.REP);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> namesOf(Collection<UUID> personIds) {
        return people.findAllById(personIds).stream().collect(Collectors.toMap(Person::getId, Person::getName));
    }

    @Transactional
    PersonView add(NewPerson request) {
        company.checkIsNoDemo();
        var person = new Person(request.name().strip(), IndianMobile.normalize(request.phone()), request.role(),
                request.area(), pins.encode(request.pin()), clock.instant());
        try {
            return PersonView.of(people.saveAndFlush(person));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("That mobile number is already in use");
        }
    }

    @Transactional
    PersonView setActive(UUID id, boolean active, CurrentUser admin) {
        company.checkIsNoDemo();
        if (id.equals(admin.id())) {
            throw new ConflictException("You cannot switch off your own account");
        }
        Person person = people.findById(id).orElseThrow(() -> new NotFoundException("No such person"));
        person.setActive(active);
        return PersonView.of(person);
    }
}
