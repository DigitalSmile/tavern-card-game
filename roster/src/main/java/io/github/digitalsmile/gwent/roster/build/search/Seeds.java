package io.github.digitalsmile.gwent.roster.build.search;

/// The seeds of the Deck builder's trials (ADR 0187): SplitMix64's finaliser, so neighbouring trials share
/// nothing and a rebuild is reproducible from its own inputs (game-flow 3.3: "Seeded from Run seed, Character id
/// and Collection version").
final class Seeds {

    private Seeds() {
    }

    /// `seed` mixed with `value`.
    static long mix(long seed, long value) {
        long z = seed + (value + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
