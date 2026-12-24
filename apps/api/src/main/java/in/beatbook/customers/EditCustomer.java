package in.beatbook.customers;

import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.FieldMerge;
import in.beatbook.sync.PhoneOperation;
import in.beatbook.sync.RecordEdit;

import org.springframework.stereotype.Component;

@Component
class EditCustomer implements PhoneOperation<RecordEdit> {

    private final CustomerFields fields;
    private final FieldMerge merge;

    EditCustomer(CustomerFields fields, FieldMerge merge) {
        this.fields = fields;
        this.merge = merge;
    }

    @Override
    public String type() {
        return "EDIT_CUSTOMER";
    }

    @Override
    public String recordType() {
        return "CUSTOMER";
    }

    @Override
    public Class<RecordEdit> details() {
        return RecordEdit.class;
    }

    @Override
    public Result apply(UUID customerId, RecordEdit edit, CurrentUser rep) {
        return merge.merge(fields, customerId, edit, rep);
    }
}
