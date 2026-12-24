package in.beatbook.leads;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.identity.PeopleDirectory;
import in.beatbook.shared.ConflictException;
import in.beatbook.shared.NotFoundException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reps work with their own leads. Everyone else allowed in sees the whole organisation's. */
@Service
class LeadService {

    private static final Duration WON_LEADS_STAY_FOR = Duration.ofDays(30);

    private final LeadRepository leads;
    private final StageChangeRepository history;
    private final PeopleDirectory people;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    LeadService(LeadRepository leads, StageChangeRepository history, PeopleDirectory people,
            ApplicationEventPublisher events, Clock clock) {
        this.leads = leads;
        this.history = history;
        this.people = people;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<LeadView> board(CurrentUser user) {
        Instant wonSince = clock.instant().minus(WON_LEADS_STAY_FOR);
        List<Lead> found = user.isRep()
                ? leads.findBoardOf(user.id(), Stage.OPEN, wonSince)
                : leads.findBoard(Stage.OPEN, wonSince);

        Map<UUID, String> names = people.namesOf(found.stream().map(Lead::getOwnerId).collect(Collectors.toSet()));
        return found.stream().map(lead -> LeadView.of(lead, names.get(lead.getOwnerId()))).toList();
    }

    @Transactional(readOnly = true)
    List<HistoryEntry> history(UUID id, CurrentUser user) {
        find(id, user);
        List<StageChange> changes = history.findByLeadIdOrderByChangedAtDesc(id);
        Map<UUID, String> names = people.namesOf(
                changes.stream().map(StageChange::getChangedBy).collect(Collectors.toSet()));

        return changes.stream()
                .map(change -> new HistoryEntry(change.getFromStage(), change.getToStage(),
                        names.get(change.getChangedBy()), change.getChangedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    LeadView get(UUID id, CurrentUser user) {
        return view(find(id, user));
    }

    @Transactional
    LeadView add(UUID id, LeadDetails details, CurrentUser user) {
        Instant now = clock.instant();
        var lead = leads.saveAndFlush(new Lead(id, details.tidied(), chooseOwner(details, user), now));
        history.save(new StageChange(lead.getId(), null, Stage.NEW, user.id(), now));
        tellNewOwner(lead, user);
        return view(lead);
    }

    @Transactional
    LeadView update(UUID id, LeadDetails details, CurrentUser user) {
        Lead lead = find(id, user);
        checkVersion(lead, details.version());
        // Someone who has since left may keep the leads they had, but cannot be given new ones.
        UUID ownerId = lead.getOwnerId().equals(details.ownerId()) ? lead.getOwnerId() : chooseOwner(details, user);
        boolean changesHands = !lead.getOwnerId().equals(ownerId);
        lead.update(details.tidied(), ownerId);
        leads.saveAndFlush(lead);
        if (changesHands) {
            tellNewOwner(lead, user);
        }
        return view(lead);
    }

    private void tellNewOwner(Lead lead, CurrentUser user) {
        if (!lead.getOwnerId().equals(user.id())) {
            events.publishEvent(new LeadGiven(lead.getId(), lead.getName(), lead.getOwnerId(), user.id()));
        }
    }

    @Transactional
    LeadView move(UUID id, Stage next, Long version, CurrentUser user) {
        Lead lead = find(id, user);
        checkVersion(lead, version);
        return move(lead, next, user);
    }

    /**
     * A rep without signal cannot know the latest version, and only the stage matters here. If the lead is already
     * where they want it, there is nothing left to do.
     */
    @Transactional
    void moveOffline(UUID id, Stage next, CurrentUser rep) {
        Lead lead = find(id, rep);
        if (lead.getStage() != next) {
            move(lead, next, rep);
        }
    }

    private LeadView move(Lead lead, Stage next, CurrentUser user) {
        Stage previous = lead.getStage();
        if (!previous.canMoveTo(next)) {
            throw new ConflictException(reasonItCannotMove(previous, next));
        }

        Instant now = clock.instant();
        lead.moveTo(next, now);
        leads.saveAndFlush(lead);
        history.save(new StageChange(lead.getId(), previous, next, user.id(), now));
        if (next == Stage.WON) {
            events.publishEvent(new LeadWon(lead.getId(), lead.getName(), lead.getPhone(), lead.getOwnerId(), user.id()));
        }
        return view(lead);
    }

    private Lead find(UUID id, CurrentUser user) {
        return leads.findById(id)
                .filter(lead -> !user.isRep() || lead.getOwnerId().equals(user.id()))
                .orElseThrow(() -> new NotFoundException("No such lead"));
    }

    private UUID chooseOwner(LeadDetails details, CurrentUser user) {
        if (user.isRep()) {
            return user.id();
        }
        if (details.ownerId() == null || !people.isActiveRep(details.ownerId())) {
            throw new ConflictException("Choose a rep who is still active");
        }
        return details.ownerId();
    }

    private LeadView view(Lead lead) {
        return LeadView.of(lead, people.namesOf(Set.of(lead.getOwnerId())).get(lead.getOwnerId()));
    }

    private static void checkVersion(Lead lead, Long version) {
        if (!lead.getVersion().equals(version)) {
            throw ConflictException.changedBySomeoneElse();
        }
    }

    private static String reasonItCannotMove(Stage from, Stage to) {
        if (from == to) {
            return "This lead is already there";
        }
        return switch (from) {
            case WON -> "This lead is won and already a customer, so it cannot move";
            case LOST -> "Move a lost lead back to Contacted first";
            default -> "Send a quote before marking this lead won";
        };
    }

    record HistoryEntry(Stage from, Stage to, String by, Instant at) {
    }
}
