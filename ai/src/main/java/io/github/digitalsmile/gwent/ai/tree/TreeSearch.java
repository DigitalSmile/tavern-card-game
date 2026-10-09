package io.github.digitalsmile.gwent.ai.tree;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.belief.Dealer;
import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.sampling.Determinizer;
import io.github.digitalsmile.gwent.ai.search.Branching;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/// The determinized tree search every Character runs (game-flow 2.1, ADR 0103).
///
/// Each iteration deals the hidden cards anew ([Determinizer], from the Character's [Belief]) and
/// walks the tree from the root.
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
/// **Choice.** The root action of the most visits; with `risk`, among those within half of it the one
/// of the best `Q + RISK · risk · spread`. A [Conduct] may take the best worst case among lines of
/// about the same value, a unit over a special card of about the same value, or pass once the round
/// looks won. A search without a clock is a function of its arguments.
public final class TreeSearch {

    /// The exploration constant `c`.
    public static final double EXPLORATION = 0.5;
    /// Points of evaluation that make `tanh` reach 0.76: about a round's worth.
    public static final double SCALE = 60;
    /// How much a unit of `risk` weighs a root action's spread of values.
    static final double RISK = 0.5;
    /// Actions a playout applies at most before it is evaluated as it stands.
    static final int MAX_PLAYOUT = 400;
    /// Iterations between looks at the clock.
    static final int CLOCK_EVERY = 8;

    private final Engine engine;
    private final Evaluator evaluator;
    private final ActionFilter filter;
    private final Prior prior;
    private final Budget budget;
    private final double risk;
    private final Belief belief;
    private final Conduct conduct;
    private final Playout playout;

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
        this.evaluator = Objects.requireNonNull(evaluator, "evaluator");
        this.filter = Objects.requireNonNull(filter, "filter");
        this.prior = Objects.requireNonNull(prior, "prior");
        this.budget = Objects.requireNonNull(budget, "budget");
        if (!(risk >= -1 && risk <= 1)) {
            throw new IllegalArgumentException("risk must be in [-1, 1]: " + risk);
        }
        this.risk = risk;
        this.belief = Objects.requireNonNull(belief, "belief");
        this.conduct = Objects.requireNonNull(conduct, "conduct");
        this.playout = new Playout(Objects.requireNonNull(pass, "pass"), filter);
    }

    /// A root action and what the search saw of it.
    ///
    /// @param action an action of the root
    /// @param visits iterations through it
    /// @param mean   its mean value for the searching player, `0..1`
    public record Visit(Action action, int visits, double mean) {
    }

    /// A tree kept between the decisions of a match (ADR 0106): its root stands for one real state of a
    /// round, and steps down the actions applied to it.
    public static final class Tree {

        private Node root = new Node(Prior.NEUTRAL);
        private final int round;
        private long key;

        private Tree(GameState state) {
            round = state.round();
            key = state.searchKey();
        }

        /// The iterations its root has seen.
        public int visits() {
            return root.visits;
        }
    }

    /// A new tree rooted at `state`.
    public Tree tree(GameState state) {
        return new Tree(state);
    }

    /// Whether `tree`'s root stands for `state`.
    public boolean follows(Tree tree, GameState state) {
        return tree.round == state.round() && tree.key == state.searchKey();
    }

    /// Steps `tree` down `action`, applied to `before` (its root's state) giving `after`. False when
    /// the tree did not stand for `before`, never tried the action, or the round ended: the tree is
    /// then of no more use.
    public boolean advance(Tree tree, GameState before, Action action, GameState after) {
        if (!follows(tree, before) || after.isOver() || after.round() != tree.round) {
            return false;
        }
        var child = tree.root.children.get(ActionKey.of(before, before.activePlayer(), action));
        if (child == null) {
            return false;
        }
        tree.root = child;
        tree.key = after.searchKey();
        return true;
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
        return search(state, me, rng, clock, risk);
    }

    /// Like [#search(GameState, int, Pcg32, LongSupplier)], with `risk` for this decision (a tilted
    /// Character's, ADR 0105).
    public Result search(GameState state, int me, Pcg32 rng, LongSupplier clock, double risk) {
        return search(state, me, rng, clock, risk, null);
    }

    /// Like [#search(GameState, int, Pcg32, LongSupplier, double)], growing `tree` (which must stand
    /// for `state`) instead of a new one; `null` for a new one.
    public Result search(GameState state, int me, Pcg32 rng, LongSupplier clock, double risk, Tree tree) {
        if (tree != null && !follows(tree, state)) {
            throw new IllegalArgumentException("the tree stands for another position");
        }
        if (!(risk >= -1 && risk <= 1)) {
            throw new IllegalArgumentException("risk must be in [-1, 1]: " + risk);
        }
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
        var root = tree == null ? new Node(Prior.NEUTRAL) : tree.root;
        var run = new Run(state, me, rng);
        int iterations = 0;
        while (iterations < budget.iterations()) {
            run.iterate(root);
            iterations++;
            if (iterations % CLOCK_EVERY == 0 && deadline != Long.MAX_VALUE && clock.getAsLong() >= deadline) {
                break;
            }
        }
        return result(root, real, legal, iterations, risk);
    }

    private Result result(Node root, LinkedHashMap<ActionKey, Action> real, List<Action> legal, int iterations,
                          double risk) {
        var visits = new ArrayList<Visit>();
        var nodes = new ArrayList<Node>();
        real.forEach((key, action) -> {
            var child = root.children.get(key);
            if (child != null && child.visits > 0) {
                visits.add(new Visit(action, child.visits, child.mean()));
                nodes.add(child);
            }
        });
        if (visits.isEmpty()) {
            return new Result(legal.getFirst(), iterations, List.of());
        }
        int pick = pick(visits, nodes, risk);
        var chosen = visits.get(pick).action();
        visits.sort((a, b) -> Integer.compare(b.visits(), a.visits()));
        return new Result(chosen, iterations, List.copyOf(visits));
    }

    /// Grows `tree` (which must stand for `state`) as player `me` while someone else is to act: iterations
    /// until `stop` says so or its root has seen `cap`. Returns the iterations run.
    public int ponder(GameState state, int me, Pcg32 rng, BooleanSupplier stop, Tree tree, int cap) {
        if (!follows(tree, state)) {
            throw new IllegalArgumentException("the tree stands for another position");
        }
        if (state.isOver() || state.phase() != Phase.PLAYING) {
            return 0;
        }
        var run = new Run(state, me, rng);
        int iterations = 0;
        while (tree.root.visits < cap && !stop.getAsBoolean()) {
            run.iterate(tree.root);
            iterations++;
        }
        return iterations;
    }

    /// The index of the root action to take of `visits` (their nodes in `nodes`): the most visited, or
    /// with `risk` the best `Q + RISK · risk · spread` within half of it, then the [Conduct]'s worst case,
    /// units first and safe pass.
    int pick(List<Visit> visits, List<Node> nodes, double risk) {
        int most = visits.stream().mapToInt(Visit::visits).max().orElseThrow();
        int pick = -1;
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            var visit = visits.get(i);
            if (risk == 0 ? visit.visits() < most : 2 * visit.visits() < most) {
                continue;
            }
            double score = risk == 0 ? visit.mean() : visit.mean() + RISK * risk * nodes.get(i).spread();
            if (score > best) {
                best = score;
                pick = i;
            }
        }
        if (conduct.worstCase() > 0) {
            pick = worstCase(visits, nodes, most);
        }
        if (conduct.unitsFirst() > 0 && visits.get(pick).action() instanceof PlaySpecial) {
            pick = unitsFirst(visits, nodes, most, pick);
        }
        if (conduct.safePass() > 0) {
            for (int i = 0; i < visits.size(); i++) {
                var node = nodes.get(i);
                if (visits.get(i).action() instanceof Pass && 4 * node.visits >= most
                        && node.roundRate() >= conduct.safePass()) {
                    pick = i;
                }
            }
        }
        return pick;
    }

    /// Among the actions within half of the most visits whose mean is within [Conduct#worstCase] points
    /// of the best mean, the one whose worst line is the best.
    private int worstCase(List<Visit> visits, List<Node> nodes, int most) {
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            if (2 * visits.get(i).visits() >= most) {
                best = Math.max(best, points(nodes.get(i).mean()));
            }
        }
        int pick = -1;
        double safest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            var node = nodes.get(i);
            if (2 * visits.get(i).visits() >= most && points(node.mean()) >= best - conduct.worstCase()
                    && node.worst > safest) {
                safest = node.worst;
                pick = i;
            }
        }
        return pick;
    }

    /// For a special card picked at `pick`: the best unit played among the actions within half of the
    /// most visits whose mean is within [Conduct#unitsFirst] points of the special's; the special
    /// without one.
    private int unitsFirst(List<Visit> visits, List<Node> nodes, int most, int pick) {
        double floor = points(nodes.get(pick).mean()) - conduct.unitsFirst();
        int unit = pick;
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            double mean = points(nodes.get(i).mean());
            if (visits.get(i).action() instanceof PlayCard && 2 * visits.get(i).visits() >= most && mean >= floor
                    && mean > best) {
                best = mean;
                unit = i;
            }
        }
        return unit;
    }

    /// A value back in points: the inverse of the squashing.
    static double points(double value) {
        double x = Math.clamp(2 * value - 1, -0.999_999, 0.999_999);
        return SCALE * 0.5 * Math.log((1 + x) / (1 - x));
    }

    /// One search's iterations from one root.
    private final class Run {

        private final GameState root;
        private final int me;
        private final Pcg32 rng;
        /// The number of the searching player's turn the root belongs to, or the one before the
        /// opponent's turn it lies in; turns alternate while neither player has passed.
        private final int ownTurn;
        private final Dealer dealer;

        Run(GameState root, int me, Pcg32 rng) {
            this.root = root;
            this.me = me;
            this.rng = rng;
            this.dealer = belief.prepare(root, me);
            boolean mine = root.pendingChoice().map(PendingChoice::turnPlayer).orElse(root.activePlayer()) == me;
            this.ownTurn = mine ? root.turn() : root.turn() - 1;
        }

        void iterate(Node top) {
            var sample = Determinizer.sample(root, me, rng, dealer);
            var path = new ArrayList<Node>();
            path.add(top);
            var node = top;
            double value;
            while (true) {
                if (ended(sample) || horizon(sample)) {
                    value = value(sample);
                    break;
                }
                int actor = sample.activePlayer();
                var legal = engine.legalActions(sample);
                if (actor == me) {
                    legal = filter.apply(sample, me, legal);
                }
                var actions = Branching.prune(sample, legal);
                var step = select(node, sample, actor, actions);
                engine.apply(sample, step.action());
                path.add(step.child());
                if (step.expanded()) {
                    value = finish(sample);
                    break;
                }
                node = step.child();
            }
            boolean won = wonRound(sample);
            for (var visited : path) {
                visited.add(value, won);
            }
        }

        private record Step(Action action, Node child, boolean expanded) {
        }

        private Step select(Node node, GameState sample, int actor, List<Action> actions) {
            boolean own = actor == me;
            double[] scores = own && !prior.neutral() ? prior.scores(sample, actions) : null;
            var seen = new HashSet<ActionKey>();
            int fresh = -1;
            ActionKey freshKey = null;
            Node best = null;
            Action bestAction = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < actions.size(); i++) {
                var key = ActionKey.of(sample, actor, actions.get(i));
                if (!seen.add(key)) {
                    continue;
                }
                var child = node.children.get(key);
                if (child == null) {
                    double h = scores == null ? Prior.NEUTRAL : scores[i];
                    if (fresh < 0 || h > (scores == null ? Prior.NEUTRAL : scores[fresh])) {
                        fresh = i;
                        freshKey = key;
                    }
                    continue;
                }
                child.available++;
                if (fresh >= 0) {
                    continue;
                }
                double q = own ? child.mean() : 1 - child.mean();
                double lambda = own ? budget.prior() : 0;
                double score = q + EXPLORATION * Math.sqrt(Math.log(child.available) / child.visits)
                        + lambda * child.prior / (1 + child.visits);
                if (score > bestScore) {
                    bestScore = score;
                    best = child;
                    bestAction = actions.get(i);
                }
            }
            if (fresh >= 0) {
                var child = new Node(scores == null ? Prior.NEUTRAL : scores[fresh]);
                child.available = 1;
                node.children.put(freshKey, child);
                return new Step(actions.get(fresh), child, true);
            }
            return new Step(bestAction, best, false);
        }

        /// Plays the line out to the horizon and values it.
        private double finish(GameState sample) {
            for (int step = 0; step < MAX_PLAYOUT && !ended(sample) && !horizon(sample); step++) {
                engine.apply(sample, playout.choose(sample, engine.legalActions(sample), me, rng));
            }
            return value(sample);
        }

        /// Whether the line ended the round won: a round gained, or the match.
        private boolean wonRound(GameState leaf) {
            if (leaf.result().isPresent()) {
                return leaf.result().get().winner() == me;
            }
            return leaf.round() != root.round() && leaf.roundWins(me) > root.roundWins(me);
        }

        private boolean ended(GameState sample) {
            return sample.isOver() || sample.round() != root.round();
        }

        /// The searching player's turn after [Budget#depth] turns of the opponent, while neither has
        /// passed.
        private boolean horizon(GameState sample) {
            return sample.activePlayer() == me && sample.pendingChoice().isEmpty() && !sample.hasPassed(0)
                    && !sample.hasPassed(1) && sample.phase() == Phase.PLAYING
                    && (sample.turn() - ownTurn) / 2 >= budget.depth();
        }

        private double value(GameState leaf) {
            double points = evaluator.evaluate(root, leaf, me);
            if (budget.noise() > 0 && Math.abs(points) < Evaluator.WIN) {
                points += budget.noise() * gaussian();
            }
            return 0.5 + 0.5 * Math.tanh(points / SCALE);
        }

        /// A standard normal number (Box–Muller).
        private double gaussian() {
            double u = 1 - rng.nextDouble();
            double v = rng.nextDouble();
            return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * v);
        }
    }
}
