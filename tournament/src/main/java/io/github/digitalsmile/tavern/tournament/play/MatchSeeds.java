package io.github.digitalsmile.tavern.tournament.play;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.random.SplitMix;

/// The seeds of a Series' Matches, drawn from the Series' seed (ADR 0166), so a Cup replays exactly from
/// its own seed (game-flow 7.3: "Seed. Shown and editable"), and the seeds of the agents playing them.
public final class MatchSeeds {

    private MatchSeeds() {
    }

    /// The seed of Match `index` (from 0) of the Series seeded `seed`: value `index` of the SplitMix64 stream
    /// seeded `seed` ([SplitMix#at]), so neighbouring Matches and Series share nothing.
    public static long of(long seed, int index) {
        return SplitMix.at(seed, index);
    }

    /// The seed of the Character's agent in `seat` of the Match seeded `seed`: `seed × 31 + 1` in the first
    /// Seat, `+ 2` in the second.
    public static long agent(long seed, Seat seat) {
        return seed * 31 + 1 + seat.player();
    }
}
