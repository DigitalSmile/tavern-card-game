package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.belief.Belief;
import io.github.digitalsmile.tavern.ai.belief.Dealer;
import io.github.digitalsmile.tavern.ai.eval.Evaluator;
import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.sampling.Determinizer;
import io.github.digitalsmile.tavern.ai.search.Branching;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/// A search's iterations down its tree (game-flow 2.1, ADR 0103): each deals the hidden cards anew
/// ([Determinizer], from the [Belief]), walks from the root choosing by `Q + c · sqrt(ln A / n) +
/// λ · H / (1 + n)` at a node whose actions all have children, gives the first action without a child
/// (of the highest Habit score) one, plays the line out with a [Playout] to the horizon and adds the
/// leaf's value to every node of the path. [TreeSearch] describes the horizon and the value.
final class Descent {

    /// Actions a playout applies at most before it is evaluated as it stands.
    static final int MAX_PLAYOUT = 400;

    private final Engine engine;
    private final Evaluator evaluator;
    private final ActionFilter filter;
    private final Prior prior;
    private final Budget budget;
    private final Belief belief;
    private final Playout playout;

    Descent(Engine engine, Evaluator evaluator, ActionFilter filter, Prior prior, Budget budget, Belief belief,
            Playout playout) {
        this.engine = engine;
        this.evaluator = evaluator;
        this.filter = filter;
        this.prior = prior;
        this.budget = budget;
        this.belief = belief;
        this.playout = playout;
    }

    /// The iterations of one search from `root`, which is not changed, as player `me`; `rng` drives the
    /// samples, the playouts and the noise.
    Walk from(GameState root, int me, Pcg32 rng) {
        return new Walk(root, me, rng);
    }

    /// One search's iterations from one root.
    final class Walk {

        private final GameState root;
        private final int me;
        private final Pcg32 rng;
        /// The number of the searching player's turn the root belongs to, or the one before the
        /// opponent's turn it lies in; turns alternate while neither player has passed.
        private final int ownTurn;
        private final Dealer dealer;

        private Walk(GameState root, int me, Pcg32 rng) {
            this.root = root;
            this.me = me;
            this.rng = rng;
            this.dealer = belief.prepare(root, me);
            boolean mine = root.pendingChoice().map(PendingChoice::turnPlayer).orElse(root.activePlayer()) == me;
            this.ownTurn = mine ? root.turn() : root.turn() - 1;
        }

        /// One iteration from `top`, the node of the root.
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
                double score = q + TreeSearch.EXPLORATION * Math.sqrt(Math.log(child.available) / child.visits)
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
            return 0.5 + 0.5 * Math.tanh(points / TreeSearch.SCALE);
        }

        /// A standard normal number (Box–Muller).
        private double gaussian() {
            double u = 1 - rng.nextDouble();
            double v = rng.nextDouble();
            return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * v);
        }
    }
}
