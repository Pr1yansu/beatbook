package in.beatbook.products;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ProductsOnPhones implements SyncedRecords {

    private final ProductRepository products;

    ProductsOnPhones(ProductRepository products) {
        this.products = products;
    }

    @Override
    public String type() {
        return "PRODUCT";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        return products.findAllById(ids).stream()
                .filter(Product::isActive)
                .collect(Collectors.toMap(Product::getId, ProductView::of));
    }
}
