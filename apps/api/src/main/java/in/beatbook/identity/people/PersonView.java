package in.beatbook.identity.people;

import java.util.UUID;

import in.beatbook.identity.Role;

public record PersonView(UUID id, String name, String phone, Role role, String area, boolean active,
        boolean platformOwner, boolean approver, boolean shared) {

    public static PersonView of(Person person) {
        return new PersonView(person.getId(), person.getName(), person.getPhone(),
                person.getRole(), person.getArea(), person.isActive(), person.isPlatformOwner(),
                person.isApprover(), person.isShared());
    }
}
