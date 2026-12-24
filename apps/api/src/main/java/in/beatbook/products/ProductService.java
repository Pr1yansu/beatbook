package in.beatbook.products;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProductService implements PriceList {

    private final ProductRepository products;
    private final Stock stock;

    ProductService(ProductRepository products, Stock stock) {
        this.products = products;
        this.stock = stock;
    }

    @Transactional(readOnly = true)
    List<ProductView> all() {
        return products.findByActiveTrueOrderByNameAscPackAsc().stream().map(ProductView::of).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Item> onSale(Collection<UUID> productIds) {
        return products.findByActiveTrueAndIdIn(productIds).stream()
                .map(product -> new Item(product.getId(), product.getName() + " " + product.getPack(),
                        product.getPricePaise()))
                .collect(Collectors.toMap(Item::productId, item -> item));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(Map<UUID, Integer> quantities) {
        if (!stock.take(quantities)) {
            throw new ConflictException(products.findAllById(quantities.keySet()).stream()
                    .filter(product -> stock.left(product.getId()) < quantities.get(product.getId()))
                    .findFirst()
                    .map(product -> shortage(product, stock.left(product.getId())))
                    .orElse("The stock changed just now. Try again."));
        }
    }

    private static String shortage(Product product, int left) {
        String name = product.getName() + " " + product.getPack();
        return left == 0 ? name + " is out of stock" : "Only %d of %s left".formatted(left, name);
    }

    @Transactional
    ProductView add(NewProduct details) {
        return ProductView.of(products.save(new Product(details)));
    }

    @Transactional
    ProductView changePrice(UUID id, long pricePaise) {
        Product product = find(id);
        product.changePrice(pricePaise);
        return ProductView.of(product);
    }

    /** Adds to whatever is there now. Setting a total instead would undo orders that arrived meanwhile. */
    @Transactional
    ProductView addStock(UUID id, int quantity) {
        stock.add(id, quantity);
        return ProductView.of(find(id));
    }

    private Product find(UUID id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("No such product"));
    }
}
