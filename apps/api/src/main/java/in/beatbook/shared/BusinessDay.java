package in.beatbook.shared;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Every organisation works in India, so "today" means the same day for all of them. */
public final class BusinessDay {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private BusinessDay() {
    }

    public static LocalDate of(Instant moment) {
        return LocalDate.ofInstant(moment, INDIA);
    }

    public static Instant startOf(Instant moment) {
        return startOf(of(moment));
    }

    public static Instant startOf(LocalDate day) {
        return day.atStartOfDay(INDIA).toInstant();
    }
}
