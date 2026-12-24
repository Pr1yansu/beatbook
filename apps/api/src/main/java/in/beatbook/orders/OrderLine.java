package in.beatbook.orders;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import in.beatbook.products.PriceList;

import org.hibernate.annotations.TenantId;

@Entity
class OrderLine {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private short position;
    private UUID productId;
    private String productName;
    private long pricePaise;
    private int quantity;

    protected OrderLine() {
    }

    OrderLine(int position, PriceList.Item item, int quantity) {
        this.id = UUID.randomUUID();
        this.position = (short) position;
        this.productId = item.productId();
        this.productName = item.name();
        this.pricePaise = item.pricePaise();
        this.quantity = quantity;
    }

    long totalPaise() {
        return pricePaise * quantity;
    }

    UUID getProductId() {
        return productId;
    }

    String getProductName() {
        return productName;
    }

    long getPricePaise() {
        return pricePaise;
    }

    int getQuantity() {
        return quantity;
    }
}
