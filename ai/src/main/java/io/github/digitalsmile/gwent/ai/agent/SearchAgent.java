package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.eval.Weights;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.MulliganPolicy;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.ai.tree.TreeSearch;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/// The search (plan section 7, ADR 0103): every decision outside the mulligan is a [TreeSearch]; the
/// mulligan keeps tier 1's [MulliganPolicy].
///
/// The agent's own [Pcg32] seeds each search, so without a clock a seed reproduces its play. With a
/// clock the [Budget#timeCap] holds, and the play depends on the machine's speed: the game's way. A
/// [Conduct#tilt] raises the risk of each decision by the golds the agent has lost.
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
    /// @param classes  what the cards do, for the `answers` term
    /// @param plan     its deck's Plan
    /// @param conduct  how it takes the search's answer, and its tilt
    public record Settings(Weights weights, PassPolicy pass, MulliganPolicy mulligan, ActionFilter filter,
                           Prior prior, Budget budget, double risk, Belief belief, CardClasses classes, RoundPlan plan,
                           Conduct conduct) {

        /// A plain search: tier 1's weights and rules, no Habits, [Budget#DEFAULT], what is really
        /// left of the opponent's cards, no card classes, an even plan.
        public static final Settings DEFAULT = new Settings(Weights.DEFAULT, PassPolicy.DEFAULT,
                MulliganPolicy.DEFAULT, ActionFilter.NONE, Prior.NONE, Budget.DEFAULT, 0, Belief.EXACT, CardClasses.NONE,
                RoundPlan.EVEN, Conduct.PLAIN);

        public Settings {
            Objects.requireNonNull(weights, "weights");
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(mulligan, "mulligan");
            Objects.requireNonNull(filter, "filter");
            Objects.requireNonNull(prior, "prior");
            Objects.requireNonNull(budget, "budget");
            Objects.requireNonNull(belief, "belief");
            Objects.requireNonNull(classes, "classes");
            Objects.requireNonNull(plan, "plan");
            Objects.requireNonNull(conduct, "conduct");
        }

        /// These settings with `value`.
        public Settings withBudget(Budget value) {
            return new Settings(weights, pass, mulligan, filter, prior, value, risk, belief, classes, plan, conduct);
        }

        /// These settings with `value`.
        public Settings withConduct(Conduct value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, belief, classes, plan, value);
        }

        /// These settings with `value`.
        public Settings withBelief(Belief value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, value, classes, plan, conduct);
        }
    }

    private final Settings settings;
    private final TreeSearch search;
    private final Pcg32 rng;
    private final LongSupplier clock;

    /// @param clock nanoseconds for the time cap, or `null` to count iterations alone
    public SearchAgent(Engine engine, long seed, Settings settings, LongSupplier clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.search = new TreeSearch(engine, new Evaluator(settings.weights(), settings.classes(), settings.plan()),
                settings.pass(), settings.filter(), settings.prior(), settings.budget(), settings.risk(),
                settings.belief(), settings.conduct());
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
        return search.search(state, me, Pcg32.seeded(rng.nextLong()), clock, risk(state, me)).action();
    }

    /// The risk of this decision: the Values' own, raised by the tilt per gold of `me`'s lost.
    double risk(GameState state, int me) {
        double tilt = settings.conduct().tilt();
        if (tilt == 0) {
            return settings.risk();
        }
        int lost = 0;
        for (var zone : List.of(Zone.GRAVEYARD, Zone.BANISHED)) {
            for (int id : state.cards(me, zone)) {
                var def = state.def(id);
                if (state.owner(id) == me && def.color() == CardColor.GOLD && def.type() != CardType.STRATAGEM) {
                    lost++;
                }
            }
        }
        return Math.min(1, settings.risk() + tilt * lost);
    }
}
