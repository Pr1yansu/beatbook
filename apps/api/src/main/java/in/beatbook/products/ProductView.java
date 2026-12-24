package in.beatbook.products;

import java.util.UUID;

record ProductView(UUID id, String name, String pack, Category category, long pricePaise, int stock) {

    static ProductView of(Product product) {
        return new ProductView(product.getId(), product.getName(), product.getPack(), product.getCategory(),
                product.getPricePaise(), product.getStock());
    }
}
