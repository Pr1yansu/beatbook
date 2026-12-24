package in.beatbook.notifications;

import java.time.Instant;
import java.util.UUID;

record NotificationView(UUID id, Notification.Kind kind, String title, String body, UUID recordId, Instant createdAt,
        Instant readAt) {

    static NotificationView of(Notification notification) {
        return new NotificationView(notification.getId(), notification.getKind(), notification.getTitle(),
                notification.getBody(), notification.getRecordId(), notification.getCreatedAt(),
                notification.getReadAt());
    }
}
