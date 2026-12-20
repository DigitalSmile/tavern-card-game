package io.github.digitalsmile.tavern.roster.concurrent;

import io.github.digitalsmile.tavern.roster.concurrent.Waiting.Rethrown;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaitingTest {

    private static Waiting waiting(Rethrown rethrown) {
        return new Waiting(e -> new CancellationException("stopped: " + e.getClass().getSimpleName()), rethrown,
                cause -> new IllegalStateException("failed", cause));
    }

    private static <T> CompletableFuture<T> failed(Throwable failure) {
        return CompletableFuture.failedFuture(failure);
    }

    @Test
    void aWaitGivesTheValue() {
        assertEquals("deck", waiting(Rethrown.NOTHING).get(CompletableFuture.completedFuture("deck")));
    }

    @Test
    void anInterruptedWaitKeepsTheFlagAndThrowsWhatTheWaiterWants() {
        Thread.currentThread().interrupt();
        var thrown = assertThrows(CancellationException.class, () -> waiting(Rethrown.RUNTIME)
                .get(new CompletableFuture<String>()));
        assertEquals("stopped: InterruptedException", thrown.getMessage());
        assertTrue(Thread.interrupted(), "the flag is set again");
    }

    @Test
    void nothingRethrownWrapsEveryFailure() {
        var failure = new IllegalArgumentException("bad");
        var thrown = assertThrows(IllegalStateException.class, () -> waiting(Rethrown.NOTHING).get(failed(failure)));
        assertEquals("failed", thrown.getMessage());
        assertSame(failure, thrown.getCause());
    }

    @Test
    void runtimeRethrowsARuntimeExceptionAndWrapsAnError() {
        var failure = new IllegalArgumentException("bad");
        assertSame(failure, assertThrows(IllegalArgumentException.class,
                () -> waiting(Rethrown.RUNTIME).get(failed(failure))));
        var error = new AssertionError("worse");
        assertSame(error, assertThrows(IllegalStateException.class,
                () -> waiting(Rethrown.RUNTIME).get(failed(error))).getCause());
    }

    @Test
    void uncheckedRethrowsAnErrorAndWrapsACheckedException() {
        var error = new AssertionError("worse");
        assertSame(error, assertThrows(AssertionError.class, () -> waiting(Rethrown.UNCHECKED).get(failed(error))));
        var checked = new IOException("disk");
        assertInstanceOf(IOException.class, assertThrows(IllegalStateException.class,
                () -> waiting(Rethrown.UNCHECKED).get(failed(checked))).getCause());
    }

    @Test
    void aCancelledFutureIsACancellation() {
        var future = new CompletableFuture<String>();
        future.completeExceptionally(new CancellationException("the search is closed"));
        assertThrows(CancellationException.class, () -> waiting(Rethrown.NOTHING).get(future));
    }
}
