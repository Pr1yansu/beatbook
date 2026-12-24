package in.beatbook.messages;

import java.util.List;

/** The service that carries messages. There is a real one for WhatsApp, and a stand-in for tests and demos. */
interface MessagingProvider {

    /** Returns the provider's id for the message. Throws if it was not accepted. */
    String send(Outgoing message);

    record Outgoing(String fromNumberId, String toPhone, String body, String template, List<String> parameters) {
    }
}
