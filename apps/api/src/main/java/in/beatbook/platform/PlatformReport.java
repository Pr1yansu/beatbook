package in.beatbook.platform;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import in.beatbook.shared.BusinessDay;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PlatformReport {

    private final JdbcClient jdbc;
    private final Clock clock;

    PlatformReport(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** The last {@code days} days including today, and the totals of as many days before them to compare with. */
    @Transactional(readOnly = true)
    Report lastDays(int days, UUID asking) {
        LocalDate today = BusinessDay.of(clock.instant());
        LocalDate first = today.minusDays(days - 1L);

        List<Day> perDay = ask("select * from platform_days(?, ?, ?)", Day.class, asking, first, today).list();
        if (perDay.isEmpty()) {
            throw new AccessDeniedException("Not the platform owner");
        }
        List<Company> companies =
                ask("select * from platform_companies(?, ?, ?)", Company.class, asking, first, today).list();
        Health health = ask("select * from platform_health(?, ?, ?)", Health.class, asking, first, today).single();

        LocalDate before = first.minusDays(1);
        Totals previous = ask("""
                select coalesce(sum(orders), 0) as orders, coalesce(sum(sales_paise), 0) as sales_paise,
                       coalesce(sum(visits), 0) as visits
                from platform_days(?, ?, ?)""", Totals.class, asking, first.minusDays(days), before).single();
        return new Report(perDay, previous, companies, health);
    }

    private <T> JdbcClient.MappedQuerySpec<T> ask(String sql, Class<T> type, UUID asking, LocalDate from, LocalDate to) {
        return jdbc.sql(sql).params(asking, from, to).query(type);
    }

    record Report(List<Day> days, Totals previous, List<Company> companies, Health health) {
    }

    record Totals(long orders, long salesPaise, long visits) {
    }

    /** "People" are the reps who visited at least one shop that day. */
    record Day(LocalDate day, long orders, long salesPaise, long visits, long people) {
    }

    /** "Working" are the people who visited a shop in the period, out of everybody who can sign in. */
    record Company(String name, Instant since, long people, long working, long shops,
            long orders, long salesPaise, Instant lastSeen) {
    }

    record Health(long phones, long operations, long refused, long conflicts, long conflictsOpen,
            long messages, long messagesFailed) {
    }
}
