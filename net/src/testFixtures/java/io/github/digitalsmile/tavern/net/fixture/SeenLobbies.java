package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.net.lobby.LobbyView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// Keeps the lobby views a client gets, and waits for one.
public final class SeenLobbies implements Consumer<LobbyView> {

    public final List<LobbyView> seen = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();

    @Override
    public void accept(LobbyView view) {
        synchronized (lock) {
            seen.add(view);
            lock.notifyAll();
        }
    }

    /// The first view, from now back to the oldest, that `wanted` accepts, waiting for it.
    public LobbyView await(Predicate<LobbyView> wanted) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(Tables.SECONDS);
        synchronized (lock) {
            while (true) {
                for (var view : seen.reversed()) {
                    if (wanted.test(view)) {
                        return view;
                    }
                }
                long left = end - System.nanoTime();
                if (left <= 0) {
                    throw new AssertionError("no such view; last " + (seen.isEmpty() ? "none" : seen.getLast()));
                }
                TimeUnit.NANOSECONDS.timedWait(lock, left);
            }
        }
    }
}
