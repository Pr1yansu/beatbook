package in.beatbook.identity.auth;

class SharedPersonException extends RuntimeException {

    SharedPersonException() {
        super("Everybody who tries Beatbook signs in as this person, so no account can be connected here.");
    }
}
