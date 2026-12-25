package in.beatbook.mail;

/**
 * @param once two mails with the same value are the same mail, so sending it again after a failure is safe
 */
public record Mail(String to, String subject, String text, String html, String once) {
}
