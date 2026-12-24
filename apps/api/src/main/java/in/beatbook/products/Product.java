package in.beatbook.products;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

import org.hibernate.annotations.TenantId;

@Entity
class Product {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private String name;
    private String pack;
    @Enumerated(EnumType.STRING)
    private Category category;

    private long pricePaise;
    /** Changed only through {@link Stock}, which is safe when many orders arrive at once. */
    @Column(updatable = false)
    private int stock;

    private boolean active;

    protected Product() {
    }

    Product(NewProduct details) {
        this.id = UUID.randomUUID();
        this.name = details.name().strip();
        this.pack = details.pack().strip();
        this.category = details.category();
        this.pricePaise = details.pricePaise();
        this.stock = details.stock();
        this.active = true;
    }

    void changePrice(long pricePaise) {
        this.pricePaise = pricePaise;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    String getPack() {
        return pack;
    }

    Category getCategory() {
        return category;
    }

    long getPricePaise() {
        return pricePaise;
    }

    int getStock() {
        return stock;
    }

    boolean isActive() {
        return active;
    }
}
