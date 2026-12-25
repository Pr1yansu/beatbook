package in.beatbook.shared;

/** Something this person may not do, for a reason they should be told. */
public class RefusedException extends RuntimeException {

    public RefusedException(String message) {
        super(message);
    }
}
