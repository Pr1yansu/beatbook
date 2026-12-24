package in.beatbook.leads;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Only the rep's own leads. One that moves to another rep disappears from this phone. */
@Component
class LeadsOnPhones implements SyncedRecords {

    private final LeadRepository leads;

    LeadsOnPhones(LeadRepository leads) {
        this.leads = leads;
    }

    @Override
    public String type() {
        return "LEAD";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        return leads.findAllById(ids).stream()
                .filter(lead -> lead.getOwnerId().equals(rep.id()))
                .collect(Collectors.toMap(Lead::getId, lead -> LeadView.of(lead, null)));
    }
}
