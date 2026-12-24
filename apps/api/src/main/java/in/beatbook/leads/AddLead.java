package in.beatbook.leads;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.PhoneOperation;

import org.springframework.stereotype.Component;

@Component
class AddLead implements PhoneOperation<LeadDetails> {

    private final LeadService leads;

    AddLead(LeadService leads) {
        this.leads = leads;
    }

    @Override
    public String type() {
        return "ADD_LEAD";
    }

    @Override
    public String recordType() {
        return "LEAD";
    }

    @Override
    public Class<LeadDetails> details() {
        return LeadDetails.class;
    }

    @Override
    public Result apply(UUID id, LeadDetails details, CurrentUser rep) {
        leads.add(id, details, rep);
        return Result.APPLIED;
    }
}
