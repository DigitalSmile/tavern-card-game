package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.belief.Belief;
import io.github.digitalsmile.tavern.ai.eval.Evaluator;
import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;
import io.github.digitalsmile.tavern.ai.search.Branching;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/// The determinized tree search every Character runs (game-flow 2.1, ADR 0103).
///
/// Each iteration ([Descent]) deals the hidden cards anew
/// ([Determinizer][io.github.digitalsmile.tavern.ai.sampling.Determinizer], from the Character's [Belief])
/// and walks the tree from the root.
/// Edges are [ActionKey]s, so a node gathers every sample in which its action was possible; a child
/// counts how often it was ([Node#available]). At a node whose actions all have children the actor
/// picks
///
/// ```
/// score(a) = Q(a) + c · sqrt(ln A(a) / n(a)) + λ · H(a) / (1 + n(a))
/// ```
///
/// with `Q` from the actor's view, `A` the availability, `H` the Habit score ([Prior]) and `λ` the
/// [Budget#prior] (the opponent has no prior: its Habits are not known). Otherwise the action without
/// a child of the highest `H` (then in [Branching]'s order) gets one, and a [Playout] finishes the
/// line. The searching player keeps to its filter at each of its own nodes.
///
/// **Horizon.** A line ends at the end of the round, or, while neither player has passed, at the
/// searching player's turn after [Budget#depth] turns of the opponent: every leaf of a round still
/// being played then lies at the same point, after the opponent's replies. A pass plays the rest of
/// the round out. The
/// leaf's value is the [Evaluator]'s in points plus Gaussian noise of [Budget#noise], squashed to
/// `0..1` by `0.5 + 0.5 · tanh(v / SCALE)`.
///
/// **Choice** ([RootChoice]). The root action of the most visits; with [Risk], among those within half
/// of it the one of the best `Q + WEIGHT · risk · spread`. A [Conduct] may take the best worst case
/// among lines of about the same value, a unit over a special card of about the same value, or pass
/// once the round looks won. A search without a clock is a function of its arguments.
///
/// A [Tree] kept between decisions grows over several searches (ADR 0106).
public final class TreeSearch {

    /// The exploration constant `c`.
    public static final double EXPLORATION = 0.5;
    /// Points of evaluation that make `tanh` reach 0.76: about a round's worth.
    public static final double SCALE = 60;
    /// Iterations between looks at the clock.
    static final int CLOCK_EVERY = 8;

    private final Engine engine;
    private final ActionFilter filter;
    private final Budget budget;
    private final Risk risk;
    private final Descent descent;
    private final RootChoice choice;

    /// A search that deals what is really left of the opponent's cards ([Belief#EXACT]).
    ///
    /// @param pass  the pass rules of the playouts
    /// @param risk  the Character's appetite for variance, `-1` to `1`
    public TreeSearch(Engine engine, Evaluator evaluator, PassPolicy pass, ActionFilter filter, Prior prior,
                      Budget budget, double risk) {
        this(engine, evaluator, pass, filter, prior, budget, risk, Belief.EXACT, Conduct.PLAIN);
    }

    /// @param pass    the pass rules of the playouts
    /// @param risk    the Character's appetite for variance, `-1` to `1`, unless a search is given its own
    /// @param belief  what it believes the opponent's unknown cards are
    /// @param conduct how it takes the answer
    public TreeSearch(Engine engine, Evaluator evaluator, PassPolicy pass, ActionFilter filter, Prior prior,
                      Budget budget, double risk, Belief belief, Conduct conduct) {
        this.engine = Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(evaluator, "evaluator");
        this.filter = Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(prior, "prior");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.risk = new Risk(risk);
        Objects.requireNonNull(belief, "belief");
        this.choice = new RootChoice(Objects.requireNonNull(conduct, "conduct"));
        var playout = new Playout(Objects.requireNonNull(pass, "pass"), filter);
        this.descent = new Descent(engine, evaluator, filter, prior, budget, belief, playout);
    }

    /// A root action and what the search saw of it.
    ///
    /// @param action an action of the root
    /// @param visits iterations through it
    /// @param mean   its mean value for the searching player, `0..1`
    public record Visit(Action action, int visits, double mean) {
    }

    /// Outcome of a search.
    ///
    /// @param action     the action chosen
    /// @param iterations iterations run
    /// @param root       the root's actions with children, most visited first
    public record Result(Action action, int iterations, List<Visit> root) {
    }

    /// Searches the decision of `me` in `state`, which is not changed and is read only as `me` may
    /// see it. `rng` drives the samples, the playouts and the noise; `clock` (nanoseconds, or `null`)
    /// enforces the [Budget#timeCap].
    public Result search(GameState state, int me, Pcg32 rng, LongSupplier clock) {
        return search(state, me, rng, clock, risk.value());
    }

    /// Like [#search(GameState, int, Pcg32, LongSupplier)], with `risk` for this decision (a tilted
    /// Character's, ADR 0105).
    public Result search(GameState state, int me, Pcg32 rng, LongSupplier clock, double risk) {
        return search(state, me, rng, clock, risk, null);
    }

    /// Like [#search(GameState, int, Pcg32, LongSupplier, double)], growing `tree` (which must stand
    /// for `state`) instead of a new one; `null` for a new one.
    public Result search(GameState state, int me, Pcg32 rng, LongSupplier clock, double risk, Tree tree) {
        if (tree != null && !tree.follows(state)) {
            throw new IllegalArgumentException("the tree stands for another position");
        }
        var decision = new Risk(risk);
        if (state.isOver() || state.activePlayer() != me || state.phase() != Phase.PLAYING) {
            throw new IllegalArgumentException("not a decision of player " + me + " in play");
        }
        var legal = Branching.prune(state, filter.apply(state, me, engine.legalActions(state)));
        var real = new LinkedHashMap<ActionKey, Action>();
        for (var action : legal) {
            real.putIfAbsent(ActionKey.of(state, me, action), action);
        }
        if (real.size() == 1) {
            return new Result(legal.getFirst(), 0, List.of(new Visit(legal.getFirst(), 0, 0.5)));
        }
        long deadline = clock == null || budget.timeCap().isEmpty() ? Long.MAX_VALUE
                : clock.getAsLong() + budget.timeCap().get().toNanos();
        var root = tree == null ? new Node(Prior.NEUTRAL) : tree.root();
        var walk = descent.from(state, me, rng);
        int iterations = 0;
        while (iterations < budget.iterations()) {
            walk.iterate(root);
            iterations++;
            if (iterations % CLOCK_EVERY == 0 && deadline != Long.MAX_VALUE && clock.getAsLong() >= deadline) {
                break;
            }
        }
        return choice.result(root, real, legal, iterations, decision);
    }

    /// Grows `tree` (which must stand for `state`) as player `me` while someone else is to act: iterations
    /// until `stop` says so or its root has seen `cap`. Returns the iterations run.
    public int ponder(GameState state, int me, Pcg32 rng, BooleanSupplier stop, Tree tree, int cap) {
        if (!tree.follows(state)) {
            throw new IllegalArgumentException("the tree stands for another position");
        }
        if (state.isOver() || state.phase() != Phase.PLAYING) {
            return 0;
        }
        var walk = descent.from(state, me, rng);
        int iterations = 0;
        while (tree.visits() < cap && !stop.getAsBoolean()) {
            walk.iterate(tree.root());
            iterations++;
        }
        return iterations;
    }
}
