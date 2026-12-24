package in.beatbook.shared;

import java.time.Instant;

/** Times that come from a phone, whose clock may be wrong. */
public final class PhoneClock {

    private PhoneClock() {
    }

    /** A clock that runs fast must not put a visit or an order in the future. */
    public static Instant notAfter(Instant now, Instant fromPhone) {
        return fromPhone.isAfter(now) ? now : fromPhone;
    }
}
