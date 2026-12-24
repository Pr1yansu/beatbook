package in.beatbook.notifications;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import in.beatbook.identity.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class NotificationService {

    private final NotificationRepository notifications;
    private final Clock clock;

    NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    Latest latest(CurrentUser user) {
        return new Latest(notifications.countByPersonIdAndReadAtIsNull(user.id()),
                notifications.findTop30ByPersonIdOrderByCreatedAtDesc(user.id()).stream()
                        .map(NotificationView::of)
                        .toList());
    }

    /** {@code upTo} is the newest one on the person's screen. Anything that came later stays unread. */
    @Transactional
    void markRead(Instant upTo, CurrentUser user) {
        notifications.markRead(user.id(), upTo, clock.instant());
    }

    record Latest(int unread, List<NotificationView> items) {
    }
}
