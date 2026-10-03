package io.github.digitalsmile.gwent.ai.search;

import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// Tier 1 search (plan section 7): enumerates the action sequences of one turn and scores where
/// each one ends with the [Evaluator].
///
/// A line ends when the opponent gets a free decision (their turn), when the round or match
/// ends, or after a [Pass]. Choices the opponent makes inside the turn (a Deathwish of theirs)
/// are assumed to be their best answer, so the search minimises there. Positions reached twice
/// (orders used in either order) are searched once, keyed by [GameState#searchKey()].
///
/// The search returns the best line that **plays on** and the best line that **passes**
/// separately; deciding between the two is the pass policy's job. `budget` caps the number of
/// actions applied per search: past it, positions are evaluated as they stand instead of being
/// expanded, but every action of the searched state is still tried once.
public final class TurnSearch {

    /// Default number of actions applied per search.
    public static final int DEFAULT_BUDGET = 1_500;

    private final Engine engine;
    private final Evaluator evaluator;
    private final int budget;

    public TurnSearch(Engine engine, Evaluator evaluator, int budget) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.evaluator = Objects.requireNonNull(evaluator, "evaluator");
        if (budget < 1) {
            throw new IllegalArgumentException("budget must be positive: " + budget);
        }
        this.budget = budget;
    }

    /// Outcome of a search.
    ///
    /// @param play  best line without a pass, if any
    /// @param pass  best line ending in a pass, if passing is possible
    /// @param nodes actions applied
    public record Result(Optional<Line> play, Optional<Line> pass, int nodes) {

        /// The line that plays on, or the pass line if nothing else is possible. The two are not
        /// compared by value: card advantage makes passing look good in any single turn, which is
        /// why the pass decision is left to rules.
        public Line best() {
            return play.or(() -> pass).orElseThrow();
        }
    }

    /// Searches the turn of `me` from `root`, which must be `me`'s decision. `root` is not changed.
    public Result search(GameState root, int me) {
        if (root.isOver() || root.activePlayer() != me) {
            throw new IllegalArgumentException("not a decision of player " + me);
        }
        var run = new Run(root, me);
        var best = run.explore(root);
        return new Result(Optional.ofNullable(best.play()), Optional.ofNullable(best.pass()), run.nodes);
    }

    private record Best(Line play, Line pass) {
    }

    private final class Run {

        private final GameState root;
        private final int me;
        private final Map<Long, Best> seen = new HashMap<>();
        private int nodes;

        Run(GameState root, int me) {
            this.root = root;
            this.me = me;
        }

        Best explore(GameState state) {
            long hash = state.searchKey();
            var cached = seen.get(hash);
            if (cached != null) {
                return cached;
            }
            boolean maximise = state.activePlayer() == me;
            Line play = null;
            Line pass = null;
            List<Action> actions = Branching.prune(state, engine.legalActions(state));
            for (var action : actions) {
                var child = state.copy();
                engine.apply(child, action);
                nodes++;
                if (action instanceof Pass) {
                    pass = better(pass, leaf(child, action), maximise);
                } else if (isHorizon(child) || nodes >= budget) {
                    play = better(play, leaf(child, action), maximise);
                } else {
                    var below = explore(child);
                    if (below.play() != null) {
                        play = better(play, below.play().after(action), maximise);
                    }
                    if (below.pass() != null) {
                        pass = better(pass, below.pass().after(action), maximise);
                    }
                }
            }
            var best = new Best(play, pass);
            seen.put(hash, best);
            return best;
        }

        private Line leaf(GameState state, Action action) {
            int opp = opponent(me);
            int margin = state.round() == root.round() && !state.isOver()
                    ? state.score(me) - state.score(opp)
                    : state.roundScore(root.round(), me) - state.roundScore(root.round(), opp);
            return new Line(List.of(action), evaluator.evaluate(root, state, me), margin);
        }

        /// Where the turn's lines stop: the opponent decides freely, or the round or match is over.
        private boolean isHorizon(GameState state) {
            return state.phase() != Phase.PLAYING || state.round() != root.round()
                    || (state.activePlayer() != me && state.pendingChoice().isEmpty());
        }

        private static Line better(Line current, Line candidate, boolean maximise) {
            if (current == null) {
                return candidate;
            }
            return maximise ? (candidate.value() > current.value() ? candidate : current)
                    : (candidate.value() < current.value() ? candidate : current);
        }
    }
}
