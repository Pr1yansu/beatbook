package in.beatbook.messages;

import java.util.UUID;

/** A shop wrote to us. Published once, even if WhatsApp delivers the message again. */
public record ShopReplied(UUID customerId, String text) {
}
