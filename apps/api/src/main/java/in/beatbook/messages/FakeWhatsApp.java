package in.beatbook.messages;

import java.time.Clock;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Sends nothing. Every message counts as sent, and in the demo the shop answers its order confirmation. */
@Component
@ConditionalOnProperty(name = "beatbook.whatsapp.provider", havingValue = "fake")
class FakeWhatsApp implements MessagingProvider {

    private final Inbox inbox;
    private final WhatsAppProperties settings;
    private final Clock clock;

    FakeWhatsApp(Inbox inbox, WhatsAppProperties settings, Clock clock) {
        this.inbox = inbox;
        this.settings = settings;
        this.clock = clock;
    }

    @Override
    public String send(Outgoing message) {
        if (settings.pretendReplies() && message.template() != null) {
            inbox.receive(message.toPhone(), newId(), "Ok. Please send before 10 am.", clock.instant());
        }
        return newId();
    }

    private static String newId() {
        return "fake-" + UUID.randomUUID();
    }
}
