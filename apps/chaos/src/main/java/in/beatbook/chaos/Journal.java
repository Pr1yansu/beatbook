package in.beatbook.chaos;

import java.time.Duration;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.IntStream;

/** What the phones did and heard, written down as it happens. */
class Journal {

    private final Map<UUID, PhoneOrder> made = new ConcurrentHashMap<>();
    private final Map<UUID, Answer> answers = new ConcurrentHashMap<>();
    private final Map<Integer, LongAdder> savedPerSecond = new ConcurrentHashMap<>();
    private final Map<Fault, LongAdder> faults = new ConcurrentHashMap<>();
    private final Queue<Long> requestMillis = new ConcurrentLinkedQueue<>();
    private final Queue<Event> events = new ConcurrentLinkedQueue<>();
    private final Queue<Outage> outages = new ConcurrentLinkedQueue<>();
    private final AtomicInteger wrongClocks = new AtomicInteger();
    private volatile long startedAt;
    private volatile double seconds;
    private volatile double killedAt = -1;

    void start() {
        startedAt = System.nanoTime();
    }

    void finish() {
        seconds = now();
    }

    void made(PhoneOrder order) {
        made.put(order.orderId(), order);
    }

    void answered(PhoneOrder order, Answer answer) {
        answers.put(order.orderId(), answer);
        if (answer.isApplied()) {
            savedPerSecond.computeIfAbsent((int) now(), second -> new LongAdder()).increment();
        }
    }

    void took(Duration request) {
        requestMillis.add(request.toMillis());
    }

    void fault(Fault fault) {
        faults.computeIfAbsent(fault, any -> new LongAdder()).increment();
    }

    void wrongClock(int phone, Duration error) {
        if (wrongClocks.incrementAndGet() == 1) {
            events.add(new Event(0, "CLOCK", "Phone %d is %d minutes %s".formatted(
                    phone, Math.abs(error.toMinutes()), error.isNegative() ? "slow" : "fast")));
        }
    }

    void serverKilled() {
        killedAt = now();
        events.add(new Event(killedAt, "KILLED", "%d orders waiting on phones".formatted(waiting())));
    }

    void serverRestarted() {
        double back = now();
        outages.add(new Outage(killedAt, back));
        events.add(new Event(back, "RESTARTED", "%d orders waiting on phones".formatted(waiting())));
    }

    private int waiting() {
        return made.size() - answers.size();
    }

    private double now() {
        return (System.nanoTime() - startedAt) / 1e9;
    }

    Collection<PhoneOrder> orders() {
        return made.values();
    }

    /** Null if the phone never got an answer. */
    Answer answerFor(PhoneOrder order) {
        return answers.get(order.orderId());
    }

    double seconds() {
        return seconds;
    }

    List<Long> savedPerSecond() {
        return IntStream.rangeClosed(0, (int) seconds)
                .mapToObj(second -> savedPerSecond.getOrDefault(second, new LongAdder()).sum())
                .toList();
    }

    Map<Fault, Long> faults() {
        Map<Fault, Long> counts = new EnumMap<>(Fault.class);
        faults.forEach((fault, count) -> counts.put(fault, count.sum()));
        return counts;
    }

    List<Long> requestMillis() {
        return requestMillis.stream().sorted().toList();
    }

    int wrongClocks() {
        return wrongClocks.get();
    }

    List<Event> events() {
        return List.copyOf(events);
    }

    List<Outage> outages() {
        return List.copyOf(outages);
    }

    /** {@code second} counts from the start of the run. */
    record Event(double second, String type, String detail) {
    }

    record Outage(double from, double until) {
    }
}
