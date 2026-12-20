package io.github.digitalsmile.tavern.roster.concurrent;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Function;

/// How a thread waits on the work it handed to a pool (the Deck builder's trials and builds, the
/// calibration's games): the work's value, or its failure, unwrapped from the `ExecutionException` as the
/// waiter wants it. A `CancellationException` of a cancelled future passes as it is.
///
/// @param interrupted what an interrupted wait throws, from the interruption; the thread's interrupt flag is
///                    set again first
/// @param rethrown    the failures thrown as they are
/// @param failed      what any other failure throws, from its cause
public record Waiting(Function<InterruptedException, RuntimeException> interrupted, Rethrown rethrown,
                      Function<Throwable, RuntimeException> failed) {

    /// The failures of the work a wait throws as they are, unwrapped.
    public enum Rethrown {
        /// None: every failure goes through `failed`.
        NOTHING,
        /// A `RuntimeException`; an `Error` or a checked exception goes through `failed`.
        RUNTIME,
        /// A `RuntimeException` or an `Error`; a checked exception goes through `failed`.
        UNCHECKED
    }

    public Waiting {
        Objects.requireNonNull(interrupted, "interrupted");
        Objects.requireNonNull(rethrown, "rethrown");
        Objects.requireNonNull(failed, "failed");
    }

    /// The value of `future`, waiting for it.
    public <T> T get(Future<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw interrupted.apply(e);
        } catch (ExecutionException e) {
            var cause = e.getCause();
            if (cause instanceof RuntimeException failure && rethrown != Rethrown.NOTHING) {
                throw failure;
            }
            if (cause instanceof Error error && rethrown == Rethrown.UNCHECKED) {
                throw error;
            }
            throw failed.apply(cause);
        }
    }
}
