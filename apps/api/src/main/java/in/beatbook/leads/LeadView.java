package in.beatbook.leads;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record LeadView(UUID id, String name, String phone, long valueRupees, String note, Stage stage,
        List<Stage> nextStages, Instant stageChangedAt, UUID ownerId, String ownerName, long version) {

    static LeadView of(Lead lead, String ownerName) {
        return new LeadView(lead.getId(), lead.getName(), lead.getPhone(), lead.getValueRupees(), lead.getNote(),
                lead.getStage(), lead.getStage().nextStages(), lead.getStageChangedAt(),
                lead.getOwnerId(), ownerName, lead.getVersion());
    }
}
