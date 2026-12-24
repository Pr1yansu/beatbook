package in.beatbook.leads;

import java.util.UUID;

/** Someone else gave this rep a lead. */
public record LeadGiven(UUID leadId, String name, UUID ownerId, UUID byId) {
}
