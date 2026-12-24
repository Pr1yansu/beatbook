package in.beatbook.messages;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

import org.hibernate.annotations.TenantId;

@Entity
class Message {

    @Id
    private UUID id;

    @TenantId
    private UUID orgId;

    private UUID customerId;

    @Enumerated(EnumType.STRING)
    private Direction direction;

    private String body;
    private String template;
    private String[] parameters;

    @Enumerated(EnumType.STRING)
    private Status status;

    /** What WhatsApp calls this message. */
    private String providerId;

    private Instant createdAt;
    private int attempts;
    private Instant tryAfter;

    protected Message() {
    }

    static Message reply(UUID customerId, String body, Instant now) {
        var message = new Message();
        message.id = UUID.randomUUID();
        message.customerId = customerId;
        message.direction = Direction.OUT;
        message.body = body;
        message.status = Status.QUEUED;
        message.createdAt = now;
        message.tryAfter = now;
        return message;
    }

    /** {@code body} is only our own record of what the filled-in template says. */
    static Message fromTemplate(UUID customerId, String template, List<String> parameters, String body, Instant now) {
        Message message = reply(customerId, body, now);
        message.template = template;
        message.parameters = parameters.toArray(String[]::new);
        return message;
    }

    void sent(String providerId) {
        this.providerId = providerId;
        this.status = Status.SENT;
    }

    void failed() {
        status = Status.FAILED;
    }

    void tryAgainAt(Instant time) {
        attempts++;
        tryAfter = time;
    }

    /** Updates may arrive out of order, and a late "delivered" must not undo "read". */
    void progress(Status next) {
        if (next.ordinal() > status.ordinal()) {
            status = next;
        }
    }

    UUID getId() {
        return id;
    }

    UUID getCustomerId() {
        return customerId;
    }

    Direction getDirection() {
        return direction;
    }

    String getBody() {
        return body;
    }

    String getTemplate() {
        return template;
    }

    List<String> getParameters() {
        return parameters == null ? List.of() : List.of(parameters);
    }

    Status getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    int getAttempts() {
        return attempts;
    }

    enum Direction {
        OUT,
        IN
    }

    /** In the order they happen. */
    enum Status {
        QUEUED,
        SENT,
        DELIVERED,
        READ,
        FAILED,
        RECEIVED
    }
}
