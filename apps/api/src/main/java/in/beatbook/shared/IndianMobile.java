package in.beatbook.shared;

/** Turns the ways people write a mobile number into the ten digits we store. */
public final class IndianMobile {

    /** Accepts "98220 55540", "+91 98220 55540" and "098220-55540". */
    public static final String PATTERN = "^(\\+91|0)?[\\s-]*[6-9]([\\s-]*\\d){9}$";

    private IndianMobile() {
    }

    /** Returns null for null, since a shop's number is optional. */
    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String digits = input.replaceAll("\\D", "");
        return digits.substring(digits.length() - 10);
    }
}
