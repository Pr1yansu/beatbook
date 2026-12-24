package in.beatbook.chaos;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;

/** Written as JSON, which the admin screen shows as it is. */
record Report(long seed, boolean passed, int phones, int made, int saved, int outOfStock, int lost, int doubled,
        int oversold, double seconds, long medianMillis, long p95Millis, Map<Fault, Long> faults, int wrongClocks,
        List<Long> savedPerSecond, List<Journal.Outage> outages, List<Journal.Event> events, List<String> problems,
        String setup) {

    private static final int PROBLEMS_SHOWN = 20;

    static Report of(Settings settings, Journal journal, Rules.Result result) {
        return new Report(settings.seed(), result.passed(), settings.phones(), journal.orders().size(), result.saved(),
                result.outOfStock(), result.lost(), result.doubled(), result.oversold(), journal.seconds(),
                percentile(journal.requestMillis(), 50), percentile(journal.requestMillis(), 95), journal.faults(),
                journal.wrongClocks(), journal.savedPerSecond(), journal.outages(), journal.events(),
                result.problems().stream().limit(PROBLEMS_SHOWN).toList(),
                "Phones, API and database on one computer with %d processors"
                        .formatted(Runtime.getRuntime().availableProcessors()));
    }

    static long percentile(List<Long> sorted, int percent) {
        return sorted.isEmpty() ? 0 : sorted.get((int) Math.ceil(sorted.size() * percent / 100.0) - 1);
    }

    void print(PrintStream out) {
        out.printf("%n%s%n", passed ? "PASSED" : "FAILED");
        out.printf("  Orders made on phones  %,d%n", made);
        out.printf("  Saved on the server    %,d%n", saved);
        out.printf("  Told out of stock      %,d%n", outOfStock);
        out.printf("  Lost %d, doubled %d, oversold %d%n", lost, doubled, oversold);
        out.printf("  Faults                 %s, %d wrong clocks, %d server kills%n", faults, wrongClocks, outages.size());
        out.printf("  Sync calls             median %d ms, 95%% within %d ms%n", medianMillis, p95Millis);
        out.printf("  Took                   %.0f s%n", seconds);
        problems.forEach(problem -> out.println("  ! " + problem));
    }
}
