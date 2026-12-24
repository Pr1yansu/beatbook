package in.beatbook.chaos;

import java.util.Random;

/** What can happen to one request. */
enum Fault {
    NONE(68),
    NEVER_ARRIVES(6),
    /** The server did the work, but the phone does not know. */
    REPLY_LOST(8),
    /** Cancelled at a random moment, so the server may or may not have seen it. */
    CUT_OFF(8),
    /** Both copies are on their way at the same time. */
    SENT_TWICE(5),
    LATE_COPY(5);

    private final int percent;

    Fault(int percent) {
        this.percent = percent;
    }

    static Fault pick(Random random) {
        int roll = random.nextInt(100);
        for (Fault fault : values()) {
            roll -= fault.percent;
            if (roll < 0) {
                return fault;
            }
        }
        throw new IllegalStateException("The percentages must add up to 100");
    }
}
