package in.beatbook.shared;

public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }

    public static ConflictException changedBySomeoneElse() {
        return new ConflictException("Someone else changed this just now. Check the latest version and try again.");
    }
}
