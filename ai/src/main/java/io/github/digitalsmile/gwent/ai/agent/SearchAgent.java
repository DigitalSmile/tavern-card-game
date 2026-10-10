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
import io.github.digitalsmile.gwent.ai.tree.Recall;
import io.github.digitalsmile.gwent.ai.tree.TreeSearch;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/// The search (plan section 7, ADR 0103): every decision outside the mulligan is a [TreeSearch]; the
/// mulligan keeps tier 1's [MulliganPolicy].
///
/// A Budget's slip and blunder weaken the play, not the judgement of when to stop (ADR 0171): every
/// decision is searched, and when the search passes the agent passes; otherwise a slip plays a random
/// action its rules allow and a blunder the one the search values least, neither of them a pass.
///
/// The agent's own [Pcg32] seeds each search, so without a clock a seed reproduces its play. With a
/// clock the [Budget#timeCap] holds, and the play depends on the machine's speed: the game's way. A
/// [Conduct#tilt] raises the risk of each decision by the golds the agent has lost, a [Conduct#gamble]
/// by the rounds it has lost, and a [Conduct#hunger] once it has played [Conduct#HUNGRY] cards without
/// a Consume (counted by the agent from its own choices).
///
/// With a [Recall] it keeps its tree between decisions (ADR 0106): the host tells it every action
/// applied, the root steps down to what was played, and a pondering agent grows the tree while others
/// are to act, up to [#PONDER_CAP] times its Budget's iterations.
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
    /// @param recall   what it keeps between decisions
    public record Settings(Weights weights, PassPolicy pass, MulliganPolicy mulligan, ActionFilter filter,
                           Prior prior, Budget budget, double risk, Belief belief, CardClasses classes, RoundPlan plan,
                           Conduct conduct, Recall recall) {

        /// A plain search: tier 1's weights and rules, no Habits, [Budget#DEFAULT], what is really
        /// left of the opponent's cards, no card classes, an even plan.
        public static final Settings DEFAULT = new Settings(Weights.DEFAULT, PassPolicy.DEFAULT,
                MulliganPolicy.DEFAULT, ActionFilter.NONE, Prior.NONE, Budget.DEFAULT, 0, Belief.EXACT, CardClasses.NONE,
                RoundPlan.EVEN, Conduct.PLAIN, Recall.NONE);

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
            Objects.requireNonNull(recall, "recall");
        }

        /// These settings with `value`.
        public Settings withBudget(Budget value) {
            return new Settings(weights, pass, mulligan, filter, prior, value, risk, belief, classes, plan, conduct, recall);
        }

        /// These settings with `value`.
        public Settings withConduct(Conduct value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, belief, classes, plan, value, recall);
        }

        /// These settings with `value`.
        public Settings withBelief(Belief value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, value, classes, plan, conduct,
                    recall);
        }

        /// These settings with `value`.
        public Settings withRecall(Recall value) {
            return new Settings(weights, pass, mulligan, filter, prior, budget, risk, belief, classes, plan, conduct,
                    value);
        }
    }

    private final Settings settings;
    private final TreeSearch search;
    private final Pcg32 rng;
    private final LongSupplier clock;
    private TreeSearch.Tree tree;
    private int unfed;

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

    /// The dump's keyword of a card that eats an ally: what feeds a hungry Character.
    static final String CONSUME = "consume";

    /// The most iterations its tree's root gathers while pondering, as a multiple of the Budget's.
    static final int PONDER_CAP = 4;

    @Override
    public synchronized Action choose(GameState state, List<Action> legalActions) {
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
        double slip = settings.budget().slip();
        boolean slips = slip > 0 && rng.nextDouble() < slip;
        double blunder = settings.budget().blunder();
        boolean blunders = !slips && blunder > 0 && rng.nextDouble() < blunder;
        var kept = settings.recall() == Recall.NONE ? null : treeFor(state);
        var result = search.search(state, me, Pcg32.seeded(rng.nextLong()), clock, risk(state, me), kept);
        var chosen = weaken(result.action(), allowed, slips, blunders, rng, () -> worst(result));
        fed(state, chosen);
        return chosen;
    }

    /// The action a decision takes (ADR 0171): `searched`, the search's, when it passes or the decision
    /// neither slips nor blunders; else a random action of `allowed` other than a pass (a slip) or
    /// `worst`, the one the search values least (a blunder). Whether to pass is always the search's.
    static Action weaken(Action searched, List<Action> allowed, boolean slips, boolean blunders, Pcg32 rng,
                         Supplier<Action> worst) {
        if (searched instanceof Pass) {
            return searched;
        }
        var plays = allowed.stream().filter(action -> !(action instanceof Pass)).toList();
        if (plays.isEmpty()) {
            return searched;
        }
        if (slips) {
            return plays.get(rng.nextInt(plays.size()));
        }
        return blunders ? worst.get() : searched;
    }

    /// The own card plays since the last that consumed: a card or an Order with the keyword `consume`.
    private void fed(GameState state, Action action) {
        switch (action) {
            case PlayCard(int id, var _, int _) -> unfed = consumes(state, id) ? 0 : unfed + 1;
            case PlaySpecial(int id) -> unfed = consumes(state, id) ? 0 : unfed + 1;
            case UseOrder(int id) when consumes(state, id) -> unfed = 0;
            default -> {
            }
        }
    }

    private static boolean consumes(GameState state, int id) {
        return state.def(id).keywords().contains(CONSUME);
    }

    /// The action of `result`'s root the search valued least, a pass left out: a blunder.
    private static Action worst(TreeSearch.Result result) {
        return result.root().stream().filter(visit -> !(visit.action() instanceof Pass))
                .min(Comparator.comparingDouble(TreeSearch.Visit::mean))
                .map(TreeSearch.Visit::action).orElse(result.action());
    }

    @Override
    public boolean watches() {
        return settings.recall() != Recall.NONE;
    }

    @Override
    public synchronized void observed(GameState before, Action action, GameState after) {
        if (tree != null && !search.advance(tree, before, action, after)) {
            tree = null;
        }
    }

    @Override
    public synchronized void ponder(GameState state, int me, BooleanSupplier stop) {
        if (settings.recall() != Recall.PONDER || state.isOver() || state.phase() != Phase.PLAYING) {
            return;
        }
        long cap = (long) PONDER_CAP * settings.budget().iterations();
        search.ponder(state, me, Pcg32.seeded(rng.nextLong()), stop, treeFor(state), (int) Math.min(cap, 1_000_000));
    }

    /// The tree it keeps, if it still stands for `state`; a new one otherwise.
    private TreeSearch.Tree treeFor(GameState state) {
        if (tree == null || !search.follows(tree, state)) {
            tree = search.tree(state);
        }
        return tree;
    }

    /// The risk of this decision: the Values' own, raised by the tilt per gold of `me`'s lost, the gamble
    /// per round `me` lost, and the hunger once `me` is hungry.
    double risk(GameState state, int me) {
        var conduct = settings.conduct();
        if (!conduct.movesRisk()) {
            return settings.risk();
        }
        double risk = settings.risk() + conduct.tilt() * goldsLost(state, me)
                + conduct.gamble() * state.roundWins(GameState.opponent(me))
                + (unfed >= Conduct.HUNGRY ? conduct.hunger() : 0);
        return Math.clamp(risk, -1, 1);
    }

    private static int goldsLost(GameState state, int me) {
        int lost = 0;
        for (var zone : List.of(Zone.GRAVEYARD, Zone.BANISHED)) {
            for (int id : state.cards(me, zone)) {
                var def = state.def(id);
                if (state.owner(id) == me && def.color() == CardColor.GOLD && def.type() != CardType.STRATAGEM) {
                    lost++;
                }
            }
        }
        return lost;
    }
}
