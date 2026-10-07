package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.eval.Weights;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.MulliganPolicy;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.sampling.Determinizer;
import io.github.digitalsmile.gwent.ai.search.TurnSearch;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/// AI tier 1 (plan section 7): one-turn lookahead with rule-based pass and mulligan.
///
/// Every decision is made afresh:
/// - **Mulligan** phase: [MulliganPolicy].
/// - **Otherwise** the state is sampled with the [Determinizer] (no peeking at hidden cards or
///   the match PRNG), the [TurnSearch] finds the best line that plays on and the best one that
///   passes, and if passing is legal the [PassPolicy] picks between them. The first action of
///   the chosen line is returned.
///
/// With [Settings#turnPlan] (the default, ADR 0015) the agent samples once per turn: every
/// decision of the turn samples with the same seed, and the searches share a
/// [TurnSearch.Memory]. As the sample depends only on public information and the seed, the
/// decision after an action that drew nothing and used no randomness starts from a position the
/// previous search has already seen. Without it, every decision draws a new sample.
///
/// The agent's own [Pcg32] drives the sampling, so a seed reproduces its play.
///
/// A Character (ADR 0099) plays as this agent with its [Settings#filter]: outside the mulligan the
/// legal actions are filtered first, and the search keeps to the filter on every own decision. A
/// filter that leaves one action decides alone; one that leaves out [Pass] keeps the agent playing.
public final class LookaheadAgent implements Agent {

    /// Tunables of tier 1.
    ///
    /// @param weights  evaluation weights
    /// @param pass     pass rules
    /// @param mulligan mulligan rules
    /// @param budget   actions the search may apply per decision
    /// @param turnPlan one sample and one search memory per turn instead of per decision
    /// @param filter   hard rules on the agent's own actions
    public record Settings(Weights weights, PassPolicy pass, MulliganPolicy mulligan, int budget, boolean turnPlan,
                           ActionFilter filter) {

        public static final Settings DEFAULT = new Settings(Weights.DEFAULT, PassPolicy.DEFAULT, MulliganPolicy.DEFAULT,
                TurnSearch.DEFAULT_BUDGET, true);

        public Settings {
            Objects.requireNonNull(weights, "weights");
            Objects.requireNonNull(pass, "pass");
            Objects.requireNonNull(mulligan, "mulligan");
            Objects.requireNonNull(filter, "filter");
        }

        /// Settings without hard rules.
        public Settings(Weights weights, PassPolicy pass, MulliganPolicy mulligan, int budget, boolean turnPlan) {
            this(weights, pass, mulligan, budget, turnPlan, ActionFilter.NONE);
        }
    }

    private final Settings settings;
    private final TurnSearch search;
    private final Pcg32 rng;
    private int plannedTurn = -1;
    private long turnSeed;
    private TurnSearch.Memory memory;

    /// @param engine the engine of the match (it knows the card scripts)
    /// @param seed   seed of the agent's own PRNG
    public LookaheadAgent(Engine engine, long seed, Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.search = new TurnSearch(engine, new Evaluator(settings.weights()), settings.budget(), settings.filter());
        this.rng = Pcg32.seeded(seed);
    }

    public LookaheadAgent(Engine engine, long seed) {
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
            return mulligan(state, me, legalActions);
        }
        var allowed = settings.filter().apply(state, me, legalActions);
        if (allowed.size() == 1) {
            return allowed.getFirst();
        }
        var result = settings.turnPlan() ? searchWithTurnPlan(state, me)
                : search.search(Determinizer.sample(state, me, rng), me);
        if (!allowed.contains(new Pass())) {
            return result.best().first();
        }
        var projected = result.play().map(line -> OptionalInt.of(line.margin())).orElse(OptionalInt.empty());
        if (result.pass().isPresent() && settings.pass().shouldPass(state, me, projected)) {
            return result.pass().get().first();
        }
        return result.play().orElseGet(() -> result.pass().orElseThrow()).first();
    }

    private TurnSearch.Result searchWithTurnPlan(GameState state, int me) {
        if (state.turn() != plannedTurn || memory == null) {
            plannedTurn = state.turn();
            turnSeed = rng.nextLong();
            memory = new TurnSearch.Memory();
        }
        return search.search(Determinizer.sample(state, me, Pcg32.seeded(turnSeed)), me, memory);
    }

    private Action mulligan(GameState state, int me, List<Action> legalActions) {
        var allowed = new ArrayList<Integer>();
        for (var action : legalActions) {
            if (action instanceof Mulligan(int id)) {
                allowed.add(id);
            }
        }
        var pick = settings.mulligan().pick(state, me, allowed);
        return pick.isPresent() ? new Mulligan(pick.getAsInt()) : new EndMulligan();
    }
}
