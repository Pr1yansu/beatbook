package in.beatbook.leads;

import java.util.UUID;

/** Published in the transaction that marks the lead won. */
public record LeadWon(UUID leadId, String name, String phone, UUID ownerId, UUID byId) {
}
