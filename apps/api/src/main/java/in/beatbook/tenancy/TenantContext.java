package in.beatbook.tenancy;

import java.util.Optional;
import java.util.UUID;

/**
 * The organisation the current thread is working for.
 *
 * <pre>{@code
 * try (var ignored = TenantContext.enter(orgId)) {
 *     // queries here only see orgId's rows
 * }
 * }</pre>
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static Scope enter(UUID orgId) {
        UUID previous = CURRENT.get();
        CURRENT.set(orgId);
        return () -> {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        };
    }

    public static Optional<UUID> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public interface Scope extends AutoCloseable {

        @Override
        void close();
    }
}
