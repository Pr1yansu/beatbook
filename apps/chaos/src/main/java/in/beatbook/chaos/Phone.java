package in.beatbook.chaos;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.UUID;

/**
 * One rep's phone. It takes orders all day whether or not there is a server, keeps them in a queue, and removes one
 * only when the server has answered for it. The app follows the same rules.
 */
class Phone implements Runnable {

    private static final int BATCH = 20;
    private static final Duration LONGEST_WAIT = Duration.ofSeconds(4);

    private final int number;
    private final int ordersToMake;
    private final World world;
    private final Journal journal;
    private final Random random;
    private final Duration clockError;
    private final BadNetwork network;
    private final Queue<PhoneOrder> waiting = new ArrayDeque<>();

    Phone(int number, String mobile, int ordersToMake, World world, Settings settings, Journal journal) {
        this.number = number;
        this.ordersToMake = ordersToMake;
        this.world = world;
        this.journal = journal;
        // Every phone has its own sequence, so the seed repeats its choices whatever the other phones do.
        this.random = new Random(settings.seed() * 1_000_003 + number);
        this.clockError = random.nextInt(10) == 0 ? Duration.ofMinutes(random.nextInt(-300, 300)) : Duration.ZERO;
        this.network = new BadNetwork(settings.api(), mobile, random, journal);
    }

    /** Signs in. Done before the trouble starts. */
    @Override
    public void run() {
        network.signIn();
        if (!clockError.isZero()) {
            journal.wrongClock(number, clockError);
        }
    }

    /** Works until every order is made and answered for, or gives up at the deadline. */
    void work(Duration day, Instant deadline) {
        Instant start = Instant.now();
        long gap = day.toMillis() / Math.max(1, ordersToMake);
        int made = 0;
        int failures = 0;
        Instant nextTry = start;

        while ((made < ordersToMake || !waiting.isEmpty()) && Instant.now().isBefore(deadline)) {
            while (made < ordersToMake && Instant.now().isAfter(start.plusMillis(gap * made + random.nextLong(gap + 1)))) {
                PhoneOrder order = takeOrder();
                waiting.add(order);
                journal.made(order);
                made++;
            }
            if (!waiting.isEmpty() && Instant.now().isAfter(nextTry)) {
                failures = sync() ? 0 : failures + 1;
                nextTry = Instant.now().plus(pause(failures));
            }
            sleep(20);
        }
    }

    private boolean sync() {
        List<PhoneOrder> batch = waiting.stream().limit(BATCH).toList();
        try {
            Map<UUID, Answer> answers = network.push(batch);
            for (PhoneOrder order : batch) {
                journal.answered(order, answers.get(order.operationId()));
                waiting.remove(order);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private PhoneOrder takeOrder() {
        List<UUID> products = List.copyOf(world.startingStock().keySet());
        Map<UUID, Integer> lines = new HashMap<>();
        if (random.nextInt(8) == 0) {
            lines.put(world.scarceProduct(), 1);
        }
        for (int i = 0; i < 3; i++) {
            lines.putIfAbsent(ordinaryProduct(products), random.nextInt(1, 25));
        }
        UUID shop = world.shops().get(random.nextInt(world.shops().size()));
        return new PhoneOrder(randomId(), randomId(), shop, Instant.now().plus(clockError), lines);
    }

    private UUID ordinaryProduct(List<UUID> products) {
        UUID product = products.get(random.nextInt(products.size()));
        return product.equals(world.scarceProduct()) ? ordinaryProduct(products) : product;
    }

    /** Taken from the phone's own sequence, so a repeated seed also repeats the ids. */
    private UUID randomId() {
        return new UUID(random.nextLong() & ~0xF000L | 0x4000L, random.nextLong() & (-1L >>> 2) | (1L << 63));
    }

    /** Doubles after each failure. The random part keeps phones from all coming back in the same instant. */
    private Duration pause(int failures) {
        if (failures == 0) {
            return Duration.ofMillis(random.nextInt(50, 250));
        }
        long wait = Math.min(LONGEST_WAIT.toMillis(), 200L << Math.min(failures, 6));
        return Duration.ofMillis(random.nextLong(wait / 2, wait + 1));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
