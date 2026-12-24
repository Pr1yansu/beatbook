package in.beatbook.identity.auth;

/** One message for every cause, so a caller cannot learn which numbers have accounts. */
class LoginFailedException extends RuntimeException {

    LoginFailedException() {
        super("Could not sign you in. Check the number and PIN, or wait 15 minutes if you tried several times.");
    }
}
