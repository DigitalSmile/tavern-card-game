package io.github.digitalsmile.tavern.tournament.run.store;

import io.github.digitalsmile.tavern.tournament.run.Run;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/// Where the Run lives between sessions (game-flow 7.3: "It saves after every Match", ADR 0168). One Run at
/// a time.
public interface RunStore {

    /// The Run kept, if there is one.
    ///
    /// @throws RunStoreException when one is there and cannot be read
    Optional<Run> load();

    /// Keeps `run`, over the one kept before.
    ///
    /// @throws RunStoreException when it cannot be written
    void save(Run run);

    /// Forgets the Run kept: it ended, or the player gave it up.
    void delete();

    /// A store in memory, empty at first: tests.
    static RunStore inMemory() {
        var held = new AtomicReference<Run>();
        return new RunStore() {
            @Override
            public Optional<Run> load() {
                return Optional.ofNullable(held.get());
            }

            @Override
            public void save(Run run) {
                held.set(run);
            }

            @Override
            public void delete() {
                held.set(null);
            }
        };
    }
}
