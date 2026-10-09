package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;

import java.util.List;

/// Puts a round-robin's ratings on game-flow's scale (2.5: T1 800–1000, T2 1100–1300, T3 1400–1600,
/// T4 1700–1900, T5 2000 and up; ADR 0107). A fit fixes only differences, so the ratings are shifted
/// by the one amount that leaves the Characters least outside their Tiers' bands: the middle of the
/// range of best shifts.
public final class Bands {

    /// The widest shift tried either way.
    static final int REACH = 3_000;

    private Bands() {
    }

    /// How far `elo` lies outside `tier`'s band; 0 inside it.
    public static double outside(double elo, StrengthTier tier) {
        double high = tier == StrengthTier.T5 ? Double.POSITIVE_INFINITY : tier.high();
        return Math.max(0, Math.max(tier.low() - elo, elo - high));
    }

    /// The shift for `elo` (fitted, averaging 0) of Characters of `tiers`, in the same order.
    public static double shift(double[] elo, List<StrengthTier> tiers) {
        double best = Double.POSITIVE_INFINITY;
        int from = 0;
        int to = 0;
        for (int shift = -REACH; shift <= REACH; shift++) {
            double total = 0;
            for (int i = 0; i < elo.length; i++) {
                total += outside(elo[i] + shift, tiers.get(i));
            }
            if (total < best - 1e-9) {
                best = total;
                from = shift;
                to = shift;
            } else if (Math.abs(total - best) <= 1e-9) {
                to = shift;
            }
        }
        return (from + to) / 2.0;
    }
}
