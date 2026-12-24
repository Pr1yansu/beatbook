package in.beatbook.visits;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.PhoneOperation;

import org.springframework.stereotype.Component;

@Component
class SaveVisit implements PhoneOperation<NewVisit> {

    private final VisitService visits;

    SaveVisit(VisitService visits) {
        this.visits = visits;
    }

    @Override
    public String type() {
        return "SAVE_VISIT";
    }

    @Override
    public String recordType() {
        return "VISIT";
    }

    @Override
    public Class<NewVisit> details() {
        return NewVisit.class;
    }

    @Override
    public Result apply(UUID id, NewVisit details, CurrentUser rep) {
        visits.save(id, details, rep);
        return Result.APPLIED;
    }
}
