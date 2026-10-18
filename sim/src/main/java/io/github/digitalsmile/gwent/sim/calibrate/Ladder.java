package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.tree.Budget;

import java.util.List;

/// The rungs the calibration moves a Character along (ADR 0107), weakest first, each with an estimate of
/// its Elo against the others. The Tuner only uses the estimates to pick its steps; `:sim:calibrate
/// ladder` measures them ([Probe] chains).
///
/// The search alone does not spread the Tiers: noise and fewer iterations weaken it little (it still
/// plays its Habits' favourite cards) and more iterations or depth strengthen it little. So the lowest
/// rungs blunder: every decision is either a random action or the one the search values least, fewer
/// of the worst ones each rung up; then the search takes over from the random actions, a rung at a time;
/// at the top it looks two turns ahead, then three.
///
/// Since ADR 0171 neither a random action nor the worst one is ever a pass: when to pass is the search's.
/// That makes the lowest rungs stronger than they were, so two rungs below them also weaken the search
/// itself (fewer iterations, more noise), and with it the judgement of when to pass. Their Elos are
/// guesses until `ladder` measures them.
///
/// The third calibration (ADR 0203) found T4s on weak decks below their band at the old top rung, so two rungs
/// above it think with 4,000 iterations three and then four turns ahead. Their decisions take about 0.2 s, far
/// under the T4s' 3 s cap in the game; their Elos are guesses from slice 4's discarded measurement (4,000
/// iterations about +48 at depth 3).
///
/// The fourth calibration (ADR 0206) found the step from the plain search to two turns ahead worth +250 for
/// chireadan on `st-symbiosis`, more than a band's middle. So two rungs between them look two turns ahead
/// but slip, a little less each rung up. Every other step it measured was worth at most 71.
public final class Ladder {

    /// A rung.
    ///
    /// @param budget how it thinks
    /// @param elo    its estimated strength, the plain [#SEARCH] at 0
    public record Rung(Budget budget, int elo) {
    }

    /// The search of the lower rungs: 400 iterations, a little noise, a fair prior.
    static final Budget SEARCH = new Budget(400, 1, 0.6);

    /// The first search two turns ahead: 800 iterations, half the noise.
    static final Budget TWO_TURNS = new Budget(800, 0.5, 0.5).withDepth(2);

    /// The rungs, weakest first.
    public static final List<Rung> RUNGS = List.of(
            new Rung(new Budget(30, 3, 0.6).withBlunder(1), -1600),
            new Rung(new Budget(100, 2, 0.6).withBlunder(1), -1530),
            new Rung(SEARCH.withBlunder(1), -1450),
            new Rung(SEARCH.withSlip(0.15).withBlunder(1), -1340),
            new Rung(SEARCH.withSlip(0.3).withBlunder(1), -1230),
            new Rung(SEARCH.withSlip(0.45).withBlunder(1), -1120),
            new Rung(SEARCH.withSlip(0.6).withBlunder(1), -1010),
            new Rung(SEARCH.withSlip(0.72).withBlunder(1), -920),
            new Rung(SEARCH.withSlip(0.84).withBlunder(1), -830),
            new Rung(SEARCH.withSlip(0.93).withBlunder(1), -760),
            new Rung(SEARCH.withSlip(1), -690),
            new Rung(SEARCH.withSlip(0.9), -600),
            new Rung(SEARCH.withSlip(0.8), -530),
            new Rung(SEARCH.withSlip(0.7), -460),
            new Rung(SEARCH.withSlip(0.6), -400),
            new Rung(SEARCH.withSlip(0.5), -340),
            new Rung(SEARCH.withSlip(0.42), -290),
            new Rung(SEARCH.withSlip(0.35), -240),
            new Rung(SEARCH.withSlip(0.28), -195),
            new Rung(SEARCH.withSlip(0.22), -155),
            new Rung(SEARCH.withSlip(0.16), -115),
            new Rung(SEARCH.withSlip(0.11), -80),
            new Rung(SEARCH.withSlip(0.07), -50),
            new Rung(SEARCH.withSlip(0.03), -20),
            new Rung(SEARCH, 0),
            new Rung(TWO_TURNS.withSlip(0.3), 30),
            new Rung(TWO_TURNS.withSlip(0.15), 55),
            new Rung(TWO_TURNS, 80),
            new Rung(new Budget(1_500, 0, 0.4).withDepth(2), 130),
            new Rung(new Budget(1_500, 0, 0.4).withDepth(3), 250),
            new Rung(new Budget(4_000, 0, 0.4).withDepth(3), 300),
            new Rung(new Budget(4_000, 0, 0.4).withDepth(4), 360));

    /// The rung the strongest Tier starts the tuning from (ADR 0203): the old top, three turns ahead at 1,500
    /// iterations. The two above it are reached only by a T4 the tuning finds too weak. 29 since ADR 0206 put
    /// two rungs below it; the same Budget as ADR 0203's 27.
    public static final int START = 29;

    private Ladder() {
    }

    /// The Budget of rung `level`, clamped to the ladder.
    public static Budget rung(int level) {
        return RUNGS.get(clamp(level)).budget();
    }

    /// The Elo of rung `level`, clamped to the ladder.
    public static int elo(int level) {
        return RUNGS.get(clamp(level)).elo();
    }

    /// `level` within the ladder.
    public static int clamp(int level) {
        return Math.clamp(level, 0, RUNGS.size() - 1);
    }

    /// The rung whose Elo lies nearest `gain` points above rung `level`'s (below for a negative gain),
    /// at least one rung away when `gain` is not 0.
    public static int toward(int level, double gain) {
        int from = clamp(level);
        double wanted = elo(from) + gain;
        int best = from;
        for (int i = 0; i < RUNGS.size(); i++) {
            if (Math.abs(RUNGS.get(i).elo() - wanted) < Math.abs(elo(best) - wanted)) {
                best = i;
            }
        }
        if (best == from && gain != 0) {
            best = clamp(from + (gain > 0 ? 1 : -1));
        }
        return best;
    }
}
