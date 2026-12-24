package in.beatbook.reports;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import in.beatbook.shared.BusinessDay;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SalesReport {

    private final JdbcClient jdbc;
    private final Clock clock;

    SalesReport(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** The last {@code days} days including today, and the total of as many days before them to compare with. */
    @Transactional(readOnly = true)
    Sales lastDays(int days) {
        LocalDate today = BusinessDay.of(clock.instant());
        LocalDate first = today.minusDays(days - 1L);
        Timestamp from = Timestamp.from(BusinessDay.startOf(first));

        List<Day> perDay = jdbc.sql("""
                        select d::date as day, coalesce(sum(o.total_paise), 0) as total_paise, count(o.id) as orders
                        from generate_series(cast(:first as date), cast(:today as date), interval '1 day') as d
                        left join sales_order o on o.org_id = current_org()
                             and (o.placed_at at time zone 'Asia/Kolkata')::date = d::date
                        group by d order by d""")
                .param("first", first).param("today", today)
                .query(Day.class).list();
        List<Total> products = totals("""
                select l.product_name as name, sum(l.price_paise * l.quantity) as total_paise
                from order_line l join sales_order o on o.id = l.order_id
                where o.org_id = current_org() and o.placed_at >= ?
                group by l.product_name order by total_paise desc limit 6""", from);
        List<Total> reps = totals("""
                select u.name, sum(o.total_paise) as total_paise
                from sales_order o join app_user u on u.id = o.rep_id
                where o.org_id = current_org() and o.placed_at >= ?
                group by u.id, u.name order by total_paise desc""", from);
        long previous = jdbc.sql("""
                        select coalesce(sum(total_paise), 0) from sales_order
                        where org_id = current_org() and placed_at >= ? and placed_at < ?""")
                .params(Timestamp.from(BusinessDay.startOf(first.minusDays(days))), from)
                .query(Long.class).single();
        return new Sales(perDay, previous, products, reps);
    }

    private List<Total> totals(String sql, Timestamp from) {
        return jdbc.sql(sql).param(from).query(Total.class).list();
    }

    record Sales(List<Day> days, long previousTotalPaise, List<Total> products, List<Total> reps) {
    }

    record Day(LocalDate day, long totalPaise, long orders) {
    }

    record Total(String name, long totalPaise) {
    }
}
