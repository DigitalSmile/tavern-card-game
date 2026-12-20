package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.ArrayList;
import java.util.List;

/// AI tier 0 (plan section 7): a random legal action, for fuzzing and as free play's weakest opponent.
///
/// Choosing uniformly among all actions would almost never pass (one Pass against dozens of
/// card placements), so "stopping" actions — [Pass] and [EndMulligan] — are taken with a fixed
/// probability `stopChance` whenever other actions exist; otherwise a uniformly random
/// non-stopping action is taken. Uses its own [Pcg32], so a seed reproduces its play.
public final class RandomAgent implements Agent {

    /// Default probability of passing or ending the mulligan when something else is possible.
    public static final double DEFAULT_STOP_CHANCE = 0.15;

    private final Pcg32 rng;
    private final double stopChance;

    public RandomAgent(long seed) {
        this(seed, DEFAULT_STOP_CHANCE);
    }

    /// @param seed        seed of the agent's own PRNG
    /// @param stopChance  probability in `[0, 1]` of choosing a stopping action when others exist
    public RandomAgent(long seed, double stopChance) {
        if (!(stopChance >= 0 && stopChance <= 1)) {
            throw new IllegalArgumentException("stopChance must be in [0, 1]: " + stopChance);
        }
        this.rng = Pcg32.seeded(seed);
        this.stopChance = stopChance;
    }

    @Override
    public Action choose(GameState state, List<Action> legalActions) {
        return pick(legalActions);
    }

    /// Chooses one element of `legalActions` (never empty) without looking at the state: a player
    /// that sees only its View plays the same way (ADR 0093).
    public Action pick(List<Action> legalActions) {
        if (legalActions.isEmpty()) {
            throw new IllegalArgumentException("no legal actions");
        }
        var stops = new ArrayList<Action>();
        var others = new ArrayList<Action>();
        for (var action : legalActions) {
            switch (action) {
                case Pass _, EndMulligan _ -> stops.add(action);
                default -> others.add(action);
            }
        }
        if (others.isEmpty() || (!stops.isEmpty() && rng.nextDouble() < stopChance)) {
            return stops.get(rng.nextInt(stops.size()));
        }
        return others.get(rng.nextInt(others.size()));
    }
}
