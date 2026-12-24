package in.beatbook.leads;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.PhoneOperation;
import jakarta.validation.constraints.NotNull;

import org.springframework.stereotype.Component;

@Component
class MoveLead implements PhoneOperation<MoveLead.Step> {

    private final LeadService leads;

    MoveLead(LeadService leads) {
        this.leads = leads;
    }

    @Override
    public String type() {
        return "MOVE_LEAD";
    }

    @Override
    public String recordType() {
        return "LEAD";
    }

    @Override
    public Class<Step> details() {
        return Step.class;
    }

    @Override
    public Result apply(UUID id, Step step, CurrentUser rep) {
        leads.moveOffline(id, step.stage(), rep);
        return Result.APPLIED;
    }

    record Step(@NotNull Stage stage) {
    }
}
