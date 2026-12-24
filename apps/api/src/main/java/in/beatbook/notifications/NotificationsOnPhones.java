package in.beatbook.notifications;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;
import in.beatbook.sync.SyncedRecords;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Travels with everything else a phone syncs, so no outside push service is needed. */
@Component
class NotificationsOnPhones implements SyncedRecords {

    private static final Duration HISTORY = Duration.ofDays(14);

    private final NotificationRepository notifications;
    private final Clock clock;

    NotificationsOnPhones(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public String type() {
        return "NOTIFICATION";
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ?> visibleTo(CurrentUser rep, Collection<UUID> ids) {
        Instant oldest = clock.instant().minus(HISTORY);
        return notifications.findAllById(ids).stream()
                .filter(notification -> notification.getPersonId().equals(rep.id()))
                .filter(notification -> notification.getCreatedAt().isAfter(oldest))
                .collect(Collectors.toMap(Notification::getId, NotificationView::of));
    }
}
