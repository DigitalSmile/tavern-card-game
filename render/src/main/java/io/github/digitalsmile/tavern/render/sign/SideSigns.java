package io.github.digitalsmile.tavern.render.sign;

/// One side's part of the [TableSigns].
///
/// @param total  its score: the power on its rows
/// @param crowns rounds won
/// @param ignite  its newest crown lighting up, from 0 (just won) to 1 (done, or never)
/// @param compare its medallion swelling as the round's winner (ADR 0059), from 0 to 1 (done, or
///                never)
public record SideSigns(int total, int crowns, double ignite, double compare) {

    /// No score, no crowns.
    public static final SideSigns EMPTY = new SideSigns(0, 0, 1, 1);

    public SideSigns {
        if (crowns < 0) {
            throw new IllegalArgumentException(crowns + " crowns");
        }
        ignite = Math.clamp(ignite, 0, 1);
        compare = Math.clamp(compare, 0, 1);
    }

    /// A side whose medallion is still.
    public SideSigns(int total, int crowns, double ignite) {
        this(total, crowns, ignite, 1);
    }
}
