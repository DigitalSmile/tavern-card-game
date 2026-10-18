package io.github.digitalsmile.gwent.tournament.play;

import io.github.digitalsmile.gwent.rules.random.SplitMix;

/// The seeds of a Series' Matches, drawn from the Series' seed (ADR 0166), so a Cup replays exactly from
/// its own seed (game-flow 7.3: "Seed. Shown and editable").
public final class MatchSeeds {

    private MatchSeeds() {
    }

    /// The seed of Match `index` (from 0) of the Series seeded `seed`: value `index` of the SplitMix64 stream
    /// seeded `seed` ([SplitMix#at]), so neighbouring Matches and Series share nothing.
    public static long of(long seed, int index) {
        return SplitMix.at(seed, index);
    }
}
