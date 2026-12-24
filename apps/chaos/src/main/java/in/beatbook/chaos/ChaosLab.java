package in.beatbook.chaos;

import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs many phones against the real API, breaks things on purpose, and then checks that every order survived.
 * Exits with 1 if one of the rules was broken.
 */
public final class ChaosLab {

    private ChaosLab() {
    }

    public static void main(String[] arguments) throws Exception {
        Settings settings = Settings.parse(arguments);
        System.out.printf("Seed %d: %d phones, %d orders, %d server kills%n",
                settings.seed(), settings.phones(), settings.orders(), settings.kills());

        Report report = run(settings);

        Files.writeString(settings.out(), JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build()
                .writeValueAsString(report));
        report.print(System.out);
        System.exit(report.passed() ? 0 : 1);
    }

    private static Report run(Settings settings) throws Exception {
        var database = new ThrowawayDatabase(settings.databaseUrl());
        database.empty();

        try (var api = new ApiProcess(settings)) {
            api.start();
            World world = World.create(database, settings);
            var journal = new Journal();
            List<Phone> phones = world.phones(settings, journal);
            signIn(phones);

            journal.start();
            Instant deadline = Instant.now().plus(settings.duration()).plus(settings.patience());
            try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
                List<Future<?>> days = new ArrayList<>();
                for (Phone phone : phones) {
                    days.add(threads.submit(() -> phone.work(settings.duration(), deadline)));
                }
                killNowAndThen(api, settings, journal);
                for (Future<?> day : days) {
                    day.get();
                }
            }
            journal.finish();
            return Report.of(settings, journal, new Rules(database, world, journal).check());
        }
    }

    private static void signIn(List<Phone> phones) throws Exception {
        // A few at a time: checking a PIN is slow by design, and signing in is not what this lab is about.
        try (var threads = Executors.newFixedThreadPool(8)) {
            for (Future<?> done : threads.invokeAll(phones.stream().map(Executors::callable).toList())) {
                done.get();
            }
        }
    }

    /** Spread evenly over the run, give or take a second or two, so that phones are always in the middle of syncing. */
    private static void killNowAndThen(ApiProcess api, Settings settings, Journal journal) throws Exception {
        var random = new Random(settings.seed());
        Duration between = settings.duration().dividedBy(settings.kills() + 1);
        for (int kill = 1; kill <= settings.kills(); kill++) {
            Thread.sleep(between.toMillis() + random.nextInt(-1000, 1000));
            api.kill();
            journal.serverKilled();
            Thread.sleep(random.nextInt(1000, 3000));
            api.start();
            journal.serverRestarted();
        }
    }
}
