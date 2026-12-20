package io.github.digitalsmile.tavern.sim.calibrate.schedule;

import io.github.digitalsmile.tavern.ai.tree.Budget;

/// What a player's games cost, roughly, for the [GameScheduler]'s order (ADR 0174): only the order
/// of the games depends on it, never their outcome.
public final class GameCost {

    /// The cost of a player whose thinking is unknown or negligible (a random agent).
    public static final double UNKNOWN = 1;

    /// The deepest look a cost counts: [Budget#ROUND] lines end with the round, a few turns on.
    static final int DEEPEST = 4;

    private GameCost() {
    }

    /// The cost of a player thinking with `budget`: every decision is searched (ADR 0171), each
    /// iteration's line as long as its depth.
    public static double of(Budget budget) {
        return (double) budget.iterations() * Math.min(budget.depth(), DEEPEST);
    }
}
