package in.beatbook.products;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Stock changes in single statements, never by reading a number and writing it back. */
@Component
class Stock {

    private final JdbcClient jdbc;

    Stock(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Takes everything or nothing. Rows are locked in the order of their ids, so two orders for the same products wait
     * for each other and never deadlock. "No key", because saving an order line already holds a light lock on its product.
     */
    boolean take(Map<UUID, Integer> quantities) {
        var wanted = List.copyOf(quantities.entrySet());
        int changed = jdbc.sql("""
                        with wanted as (
                            select * from unnest(cast(:ids as uuid[]), cast(:quantities as int[])) as w (id, quantity)
                        ), locked as (
                            select id, stock from product where id in (select id from wanted) order by id for no key update
                        )
                        update product p set stock = p.stock - w.quantity
                        from locked l join wanted w on w.id = l.id
                        where p.id = l.id and not exists (
                            select 1 from locked join wanted using (id) where locked.stock < wanted.quantity)""")
                .param("ids", wanted.stream().map(Map.Entry::getKey).toArray(UUID[]::new))
                .param("quantities", wanted.stream().map(Map.Entry::getValue).toArray(Integer[]::new))
                .update();
        return changed == wanted.size();
    }

    void add(UUID productId, int quantity) {
        jdbc.sql("update product set stock = stock + ? where id = ?").params(quantity, productId).update();
    }

    int left(UUID productId) {
        return jdbc.sql("select stock from product where id = ?").param(productId).query(Integer.class).single();
    }
}
