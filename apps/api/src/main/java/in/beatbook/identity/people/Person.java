package in.beatbook.identity.people;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import in.beatbook.identity.Role;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.TenantId;

import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "app_user")
public class Person implements Persistable<UUID> {

    private static final int MAX_WRONG_PINS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private String name;
    private String phone;

    @Enumerated(EnumType.STRING)
    private Role role;

    private String area;
    private String pinHash;
    private boolean active = true;
    private int failedLogins;
    private Instant lockedUntil;
    private Instant createdAt;

    /** Runs Beatbook itself, and looks after all companies. Nobody can be made one from inside the app. */
    @Formula("is_platform_owner(id)")
    private boolean platformOwner;

    @Formula("(select o.name from organization o where o.id = org_id)")
    private String company;

    /** Whoever runs Beatbook has closed the company for now. */
    @Formula("(select o.paused_at is not null from organization o where o.id = org_id)")
    private boolean companyPaused;

    /** Everybody knows this person's PIN, as in the public demo. */
    @Formula("(select o.shared from organization o where o.id = org_id)")
    private boolean shared;

    protected Person() {
    }

    public Person(String name, String phone, Role role, String area, String pinHash, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.phone = phone;
        this.role = role;
        this.area = area;
        this.pinHash = pinHash;
        this.createdAt = createdAt;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    public void wrongPin(Instant now) {
        failedLogins++;
        if (failedLogins >= MAX_WRONG_PINS) {
            lockedUntil = now.plus(LOCK_TIME);
            failedLogins = 0;
        }
    }

    public void loggedIn() {
        failedLogins = 0;
        lockedUntil = null;
    }

    void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public UUID getId() {
        return id;
    }

    /** Ids are set here and not by the database, so Spring Data has to be told what is new. */
    @Override
    public boolean isNew() {
        return orgId == null;
    }

    public UUID getOrgId() {
        return orgId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public Role getRole() {
        return role;
    }

    public String getArea() {
        return area;
    }

    public String getPinHash() {
        return pinHash;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isPlatformOwner() {
        return platformOwner;
    }

    public String getCompany() {
        return company;
    }

    public boolean isCompanyPaused() {
        return companyPaused;
    }

    public boolean isShared() {
        return shared;
    }
}
