package io.github.digitalsmile.gwent.render.sign;

/// One side's part of the [TableSigns].
///
/// @param total  its score: the power on its rows
/// @param crowns rounds won
/// @param ignite its newest crown lighting up, from 0 (just won) to 1 (done, or never)
public record SideSigns(int total, int crowns, double ignite) {

    /// No score, no crowns.
    public static final SideSigns EMPTY = new SideSigns(0, 0, 1);

    public SideSigns {
        if (crowns < 0) {
            throw new IllegalArgumentException(crowns + " crowns");
        }
        ignite = Math.clamp(ignite, 0, 1);
    }
}
