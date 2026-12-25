package in.beatbook.identity;

import java.util.List;
import java.util.UUID;

/** Somebody wants to open a company, and one of the approvers has to look at it. */
public record CompanyAsked(UUID requestId, String company, String person, List<Approver> approvers) {

    public record Approver(UUID userId, UUID orgId) {
    }
}
