package in.beatbook.reports;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import in.beatbook.shared.BusinessDay;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TodayReport {

    private final JdbcClient jdbc;
    private final Clock clock;

    TodayReport(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    Today read() {
        Instant now = clock.instant();
        Timestamp midnight = Timestamp.from(BusinessDay.startOf(now));
        int weekday = BusinessDay.of(now).getDayOfWeek().getValue();
        return new Today(reps(midnight, weekday), visits(midnight));
    }

    /** {@code done} counts only shops on today's route, so it never passes {@code planned}. */
    private List<Rep> reps(Timestamp midnight, int weekday) {
        return jdbc.sql("""
                        select u.id, u.name, u.area, s.synced_at,
                               count(r.id) as planned,
                               count(r.id) filter (where exists (
                                   select 1 from visit v
                                   where v.rep_id = u.id and v.customer_id = r.customer_id
                                     and v.checked_in_at >= :midnight)) as done,
                               (select count(*) from sales_order o
                                where o.rep_id = u.id and o.placed_at >= :midnight) as orders,
                               (select coalesce(sum(o.total_paise), 0) from sales_order o
                                where o.rep_id = u.id and o.placed_at >= :midnight) as ordered_paise
                        from app_user u
                        left join route_stop r on r.rep_id = u.id and r.weekday = :weekday
                        left join phone_sync s on s.rep_id = u.id
                        where u.org_id = current_org() and u.role = 'REP' and u.active
                        group by u.id, u.name, u.area, s.synced_at
                        order by ordered_paise desc, u.name""")
                .param("midnight", midnight)
                .param("weekday", weekday)
                .query((row, number) -> new Rep(row.getObject("id", UUID.class), row.getString("name"),
                        row.getString("area"), row.getInt("done"), row.getInt("planned"), row.getInt("orders"),
                        row.getLong("ordered_paise"), instant(row.getTimestamp("synced_at"))))
                .list();
    }

    private List<Visit> visits(Timestamp midnight) {
        return jdbc.sql("""
                        select v.id, v.customer_id, c.name as customer, u.name as rep, v.checked_in_at, v.outcome,
                               v.latitude, v.longitude
                        from visit v join customer c on c.id = v.customer_id join app_user u on u.id = v.rep_id
                        where v.org_id = current_org() and v.checked_in_at >= ?
                        order by v.checked_in_at desc""")
                .param(midnight)
                .query((row, number) -> new Visit(row.getObject("id", UUID.class),
                        row.getObject("customer_id", UUID.class), row.getString("customer"), row.getString("rep"),
                        instant(row.getTimestamp("checked_in_at")), row.getString("outcome"),
                        row.getObject("latitude", Double.class), row.getObject("longitude", Double.class)))
                .list();
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }

    record Today(List<Rep> reps, List<Visit> visits) {
    }

    /** {@code syncedAt} is when their phone last caught up, and null if it never did. */
    record Rep(UUID id, String name, String area, int done, int planned, int orders, long orderedPaise,
            Instant syncedAt) {
    }

    record Visit(UUID id, UUID customerId, String customerName, String repName, Instant checkedInAt, String outcome,
            Double latitude, Double longitude) {
    }
}
