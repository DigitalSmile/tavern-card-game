package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;

import java.util.Arrays;
import java.util.List;

/// What a tuning has learned of each Character's rungs (ADR 0148): the highest rung that left it below
/// the part of its band the tuning aims at ([Bands#offAim], ADR 0206) and the lowest that left it above,
/// with how far off each was. A step of the [Tuner] stays
/// strictly between the two, so a Character no longer swings across its band between the same two
/// rungs (otto-bamber's rungs in the first calibration were 2, 10, 6, 8, 5, 8, 5, 8: rung 6 too weak,
/// 8 too strong, and 7 never tried). With no rung left between them, it keeps the one that lay nearer
/// its band. Rungs are taken to grow stronger
/// upwards, as the [Ladder] orders them.
public final class Brackets {

    private final List<StrengthTier> tiers;
    private final int[] weak;
    private final double[] weakBy;
    private final int[] strong;
    private final double[] strongBy;

    /// No rung measured yet for Characters of `tiers`.
    public Brackets(List<StrengthTier> tiers) {
        this.tiers = List.copyOf(tiers);
        int n = tiers.size();
        weak = new int[n];
        strong = new int[n];
        weakBy = new double[n];
        strongBy = new double[n];
        Arrays.fill(weak, -1);
        Arrays.fill(strong, Integer.MAX_VALUE);
    }

    /// Learns what `levels` measured: `elo`, the ratings on the bands' scale, in the same order.
    public void record(int[] levels, double[] elo) {
        for (int i = 0; i < levels.length; i++) {
            var tier = tiers.get(i);
            double out = Bands.offAim(elo[i], tier);
            if (out == 0) {
                continue;
            }
            int level = Ladder.clamp(levels[i]);
            if (elo[i] < tier.low() + Bands.MARGIN) {
                if (level > weak[i] || (level == weak[i] && out < weakBy[i])) {
                    weak[i] = level;
                    weakBy[i] = out;
                }
            } else if (level < strong[i] || (level == strong[i] && out < strongBy[i])) {
                strong[i] = level;
                strongBy[i] = out;
            }
        }
    }

    /// The rung for Character `i` instead of `proposed`: the nearest to it strictly between the rungs
    /// known too weak and too strong; with none between, the one of the two that lay nearer the aim
    /// (the bottom rung for a Character too strong even there, the top for one too weak even there).
    public int narrow(int i, int proposed) {
        int top = Ladder.RUNGS.size() - 1;
        int from = weak[i] + 1;
        int to = Math.min(strong[i] - 1, top);
        if (from <= to) {
            return Math.clamp(Ladder.clamp(proposed), from, to);
        }
        if (weak[i] < 0) {
            return strong[i];
        }
        if (strong[i] > top) {
            return weak[i];
        }
        return weakBy[i] <= strongBy[i] ? weak[i] : strong[i];
    }

    /// The rung known too weak for Character `i`, -1 for none.
    public int weak(int i) {
        return weak[i];
    }

    /// The rung known too strong for Character `i`, [Integer#MAX_VALUE] for none.
    public int strong(int i) {
        return strong[i];
    }
}
