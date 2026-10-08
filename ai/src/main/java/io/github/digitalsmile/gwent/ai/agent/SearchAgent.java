package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.eval.Weights;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.MulliganPolicy;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.TreeSearch;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;

import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/// The search (plan section 7, ADR 0103): every decision outside the mulligan is a [TreeSearch]; the
/// mulligan keeps tier 1's [MulliganPolicy].
///
/// The agent's own [Pcg32] seeds each search, so without a clock a seed reproduces its play. With a
/// clock the [Budget#timeCap] holds, and the play depends on the machine's speed: the game's way.
public final class SearchAgent implements Agent {

    /// What the search is told.
    ///
    /// @param weights  evaluation weights (a Character's Values)
    /// @param pass     the pass rules its playouts follow
    /// @param mulligan mulligan rules
    /// @param filter   hard rules on the agent's own actions
    /// @param prior    its deck's Habits
    /// @param budget   iterations, noise, prior strength, time cap
    /// @param risk     appetite for variance, `-1` to `1`
    /// @param belief   what it believes the opponent's unknown cards are
    public record Settings(Weights weights, PassPolicy pass, MulliganPolicy mulligan, ActionFilter filter,
                           Prior prior, Budget budget, double risk, Belief belief) {

        /// A plain search: tier 1's weights and rules, no Habits, [Budget#DEFAULT], what is really
        /// left of the opponent's cards.
        public static final Settings DEFAULT = new Settings(Weights.DEFAULT, PassPolicy.DEFAULT,
                MulliganPolicy.DEFAULT, ActionFilter.NONE, Prior.NONE, Budget.DEFAULT, 0, Belief.EXACT);

        public Settings {
            Objects.requireNonNull(weights, "weights");
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(mulligan, "mulligan");
            Objects.requireNonNull(filter, "filter");
            Objects.requireNonNull(prior, "prior");
            Objects.requireNonNull(budget, "budget");
            Objects.requireNonNull(belief, "belief");
        }

        /// These settings with `value`.
        public Settings withBudget(Budget value) {
            return new Settings(weights, pass, mulligan, filter, prior, value, risk, belief);
        }

        /// These settings with `value`.
        public Settings withBelief(Belief value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, value);
        }
    }

    private final Settings settings;
    private final TreeSearch search;
    private final Pcg32 rng;
    private final LongSupplier clock;

    /// @param clock nanoseconds for the time cap, or `null` to count iterations alone
    public SearchAgent(Engine engine, long seed, Settings settings, LongSupplier clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.search = new TreeSearch(engine, new Evaluator(settings.weights()), settings.pass(), settings.filter(),
                settings.prior(), settings.budget(), settings.risk(), settings.belief());
        this.rng = Pcg32.seeded(seed);
        this.clock = clock;
    }

    /// An agent that counts iterations alone.
    public SearchAgent(Engine engine, long seed, Settings settings) {
        this(engine, seed, settings, null);
    }

    public SearchAgent(Engine engine, long seed) {
        this(engine, seed, Settings.DEFAULT);
    }

    @Override
    public Action choose(GameState state, List<Action> legalActions) {
        if (legalActions.isEmpty()) {
            throw new IllegalArgumentException("no legal actions");
        }
        if (legalActions.size() == 1) {
            return legalActions.getFirst();
        }
        int me = state.activePlayer();
        if (state.phase() == Phase.MULLIGAN) {
            return settings.mulligan().choose(state, me, legalActions);
        }
        var allowed = settings.filter().apply(state, me, legalActions);
        if (allowed.size() == 1) {
            return allowed.getFirst();
        }
        return search.search(state, me, Pcg32.seeded(rng.nextLong()), clock).action();
    }
}
