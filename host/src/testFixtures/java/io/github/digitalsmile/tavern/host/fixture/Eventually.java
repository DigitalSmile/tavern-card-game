package io.github.digitalsmile.tavern.host.fixture;

import java.time.Duration;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.fail;

/// Waits in a test for what another thread does (ADR 0209): a host's thread, a client's, a background
/// Series. It looks again every few milliseconds until the answer comes or [#LIMIT] has passed. A test of
/// something that must NOT happen does not use it: it asks the other side a question and waits for the answer.
public final class Eventually {

    /// How long a wait may take before the test fails: far beyond any healthy run.
    public static final Duration LIMIT = Duration.ofSeconds(120);
    private static final long PAUSE_MILLIS = 5;

    private Eventually() {
    }

    /// Waits until `condition` holds.
    ///
    /// @param what what is waited for, for the failure's message
    public static void until(BooleanSupplier condition, String what) {
        until(condition, what, LIMIT);
    }

    /// Waits until `condition` holds, for at most `limit`.
    ///
    /// @param what what is waited for, for the failure's message
    public static void until(BooleanSupplier condition, String what, Duration limit) {
        value(() -> condition.getAsBoolean() ? Optional.of(true) : Optional.empty(), what, limit);
    }

    /// Waits until `found` has a value, and returns it.
    ///
    /// @param what what is waited for, for the failure's message
    public static <T> T value(Supplier<Optional<T>> found, String what) {
        return value(found, what, LIMIT);
    }

    /// Waits until `found` has a value, for at most `limit`, and returns it.
    ///
    /// @param what what is waited for, for the failure's message
    public static <T> T value(Supplier<Optional<T>> found, String what, Duration limit) {
        long end = System.nanoTime() + limit.toNanos();
        while (true) {
            var value = found.get();
            if (value.isPresent()) {
                return value.get();
            }
            if (System.nanoTime() > end) {
                return fail("waited " + limit.toSeconds() + " s for " + what);
            }
            try {
                Thread.sleep(PAUSE_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return fail("interrupted while waiting for " + what);
            }
        }
    }
}
