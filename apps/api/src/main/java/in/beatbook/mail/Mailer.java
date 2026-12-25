package in.beatbook.mail;

public interface Mailer {

    /** Without a key there is no mail, and everything else still works. */
    boolean isSetUp();

    /** @throws RuntimeException when it was not accepted. Sending the same mail again is safe. */
    void send(Mail mail);
}
