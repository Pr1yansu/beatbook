package in.beatbook.customers;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
class Customer {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private String name;
    private String ownerName;
    private String phone;
    private String address;
    private String area;

    @Version
    private Long version;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Customer() {
    }

    Customer(String name, String ownerName, String phone, String address, String area) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.ownerName = ownerName;
        this.phone = phone;
        this.address = address;
        this.area = area;
    }

    void update(String name, String ownerName, String phone, String address, String area) {
        this.name = name;
        this.ownerName = ownerName;
        this.phone = phone;
        this.address = address;
        this.area = area;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    String getOwnerName() {
        return ownerName;
    }

    String getPhone() {
        return phone;
    }

    String getAddress() {
        return address;
    }

    String getArea() {
        return area;
    }

    Long getVersion() {
        return version;
    }
}
