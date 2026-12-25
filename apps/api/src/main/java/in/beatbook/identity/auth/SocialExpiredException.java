package in.beatbook.identity.auth;

/** The result was used before, waited too long, or belongs to somebody else's browser. */
class SocialExpiredException extends RuntimeException {

    SocialExpiredException() {
        super("That took too long. Try again.");
    }
}
