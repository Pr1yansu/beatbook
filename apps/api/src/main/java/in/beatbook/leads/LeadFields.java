package in.beatbook.leads;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import in.beatbook.identity.CurrentUser;
import in.beatbook.shared.Checked;
import in.beatbook.shared.ConflictException;
import in.beatbook.sync.EditableFields;

import org.springframework.stereotype.Component;

@Component
class LeadFields implements EditableFields {

    private final LeadService leads;
    private final Checked checked;

    LeadFields(LeadService leads, Checked checked) {
        this.leads = leads;
        this.checked = checked;
    }

    @Override
    public String recordType() {
        return "LEAD";
    }

    @Override
    public Map<String, String> read(UUID id, CurrentUser user) {
        LeadView lead = leads.get(id, user);
        Map<String, String> values = new HashMap<>();
        values.put("name", lead.name());
        values.put("phone", lead.phone());
        values.put("valueRupees", String.valueOf(lead.valueRupees()));
        values.put("note", lead.note());
        return values;
    }

    @Override
    public void write(UUID id, Map<String, String> values, CurrentUser user) {
        LeadView lead = leads.get(id, user);
        leads.update(id, checked.valid(new LeadDetails(values.get("name"), values.get("phone"),
                wholeNumber(values.get("valueRupees")), values.get("note"), lead.ownerId(), lead.version())), user);
    }

    private static Long wholeNumber(String text) {
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            throw new ConflictException("Enter the expected value");
        }
    }
}
