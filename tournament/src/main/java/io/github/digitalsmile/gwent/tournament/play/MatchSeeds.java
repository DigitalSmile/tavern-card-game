package io.github.digitalsmile.gwent.tournament.play;

/// The seeds of a Series' Matches, drawn from the Series' seed (ADR 0166), so a Cup replays exactly from
/// its own seed (game-flow 7.3: "Seed. Shown and editable").
public final class MatchSeeds {

    private MatchSeeds() {
    }

    /// The seed of Match `index` (from 0) of the Series seeded `seed`: SplitMix64's finaliser over the
    /// two, so neighbouring Matches and Series share nothing.
    public static long of(long seed, int index) {
        long z = seed + (index + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
