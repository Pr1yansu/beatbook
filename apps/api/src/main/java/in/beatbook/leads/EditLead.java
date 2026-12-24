package in.beatbook.leads;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.FieldMerge;
import in.beatbook.sync.PhoneOperation;
import in.beatbook.sync.RecordEdit;

import org.springframework.stereotype.Component;

@Component
class EditLead implements PhoneOperation<RecordEdit> {

    private final LeadFields fields;
    private final FieldMerge merge;

    EditLead(LeadFields fields, FieldMerge merge) {
        this.fields = fields;
        this.merge = merge;
    }

    @Override
    public String type() {
        return "EDIT_LEAD";
    }

    @Override
    public String recordType() {
        return "LEAD";
    }

    @Override
    public Class<RecordEdit> details() {
        return RecordEdit.class;
    }

    @Override
    public Result apply(UUID leadId, RecordEdit edit, CurrentUser rep) {
        return merge.merge(fields, leadId, edit, rep);
    }
}
