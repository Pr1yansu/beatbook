package in.beatbook.chaos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** A lab that cannot fail proves nothing, so each rule is shown a case that breaks it. */
class RulesTest {

    private static final Answer APPLIED = new Answer("APPLIED", null);

    private final UUID oil = UUID.randomUUID();
    private final World world = new World(List.of(), List.of(), Map.of(oil, 9), oil);
    private final Journal journal = new Journal();

    @Test
    void passesWhenBothSidesAgree() {
        PhoneOrder saved = made(4, APPLIED);
        made(6, new Answer("REFUSED", "Only 5 of Oil 1 L left"));

        Rules.Result result = check(Map.of(saved.orderId(), Map.of(oil, 4)), 1, 5);

        assertThat(result.passed()).isTrue();
        assertThat(result.outOfStock()).isOne();
    }

    @Test
    void findsAnOrderTheServerForgot() {
        made(4, APPLIED);

        assertThat(check(Map.of(), 0, 9).lost()).isOne();
    }

    @Test
    void findsAnOrderNobodyAnsweredFor() {
        PhoneOrder order = made(4, null);

        assertThat(check(Map.of(order.orderId(), Map.of(oil, 4)), 1, 5).lost()).isOne();
    }

    @Test
    void findsAnOrderRefusedForTheWrongReason() {
        made(4, new Answer("REFUSED", "The server could not save this"));

        assertThat(check(Map.of(), 0, 9).lost()).isOne();
    }

    @Test
    void findsAnOrderSavedTwice() {
        PhoneOrder order = made(4, APPLIED);

        assertThat(check(Map.of(order.orderId(), Map.of(oil, 8)), 1, 1).doubled()).isOne();
        assertThat(check(Map.of(order.orderId(), Map.of(oil, 4)), 2, 5).doubled()).isOne();
    }

    @Test
    void findsPacksThatDidNotExist() {
        PhoneOrder order = made(12, APPLIED);

        assertThat(check(Map.of(order.orderId(), Map.of(oil, 12)), 1, 0).oversold()).isEqualTo(3);
    }

    @Test
    void findsStockThatWasTakenForNothing() {
        PhoneOrder order = made(4, APPLIED);

        assertThat(check(Map.of(order.orderId(), Map.of(oil, 4)), 1, 1).passed()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://localhost:5544/beatbook",
            "jdbc:postgresql://db.example.com/beatbook_chaos",
            "jdbc:postgresql://localhost:5544/beatbook?x=/beatbook_chaos"})
    void refusesAnyDatabaseButItsOwn(String url) {
        assertThatThrownBy(() -> new ThrowawayDatabase(url)).isInstanceOf(IllegalArgumentException.class);
    }

    private PhoneOrder made(int quantity, Answer answer) {
        var order = new PhoneOrder(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Instant.now(),
                Map.of(oil, quantity));
        journal.made(order);
        if (answer != null) {
            journal.answered(order, answer);
        }
        return order;
    }

    private Rules.Result check(Map<UUID, Map<UUID, Integer>> saved, long rows, int stockLeft) {
        return new Rules(null, world, journal).compare(saved, rows, Map.of(oil, stockLeft));
    }
}
