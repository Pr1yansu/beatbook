package in.beatbook.shared;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Writes amounts the Indian way, such as ₹1,25,000. Paise are left out when there are none. */
public final class Rupees {

    private Rupees() {
    }

    public static String fromPaise(long paise) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.of("en", "IN"));
        format.setMaximumFractionDigits(paise % 100 == 0 ? 0 : 2);
        return format.format(BigDecimal.valueOf(paise, 2));
    }
}
