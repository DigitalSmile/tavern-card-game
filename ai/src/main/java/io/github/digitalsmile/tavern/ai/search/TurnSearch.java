package io.github.digitalsmile.tavern.ai.search;

import io.github.digitalsmile.tavern.ai.eval.Evaluator;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// Tier 1 search (plan section 7): enumerates the action sequences of one turn and scores where
/// each one ends with the [Evaluator].
///
/// A line ends when the opponent gets a free decision (their turn), when the round or match
/// ends, or after a [Pass]. Choices the opponent makes inside the turn (a Deathwish of theirs)
/// are assumed to be their best answer, so the search minimises there. Positions reached twice
/// (orders used in either order) are searched once, keyed by [GameState#searchKey()].
///
/// A [Memory] keeps those positions across the searches of one turn (ADR 0015): a later search
/// takes a position from an earlier one only if the earlier search saw its whole subtree, never
/// one the budget cut short, so it never knows less than a fresh search would.
///
/// The search returns the best line that **plays on** and the best line that **passes**
/// separately; deciding between the two is the pass policy's job. `budget` caps the number of
/// actions applied per search: past it, positions are evaluated as they stand instead of being
/// expanded, but every action of the searched state is still tried once.
///
/// An [ActionFilter] (a Character's Signature rules, ADR 0099) limits the searching player's own
/// actions at every position, so a line never holds a play the player would refuse to make.
public final class TurnSearch {

    /// Default number of actions applied per search.
    public static final int DEFAULT_BUDGET = 1_500;

    private final Engine engine;
    private final Evaluator evaluator;
    private final int budget;
    private final ActionFilter filter;

    public TurnSearch(Engine engine, Evaluator evaluator, int budget, ActionFilter filter) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.evaluator = Objects.requireNonNull(evaluator, "evaluator");
        if (budget < 1) {
            throw new IllegalArgumentException("budget must be positive: " + budget);
        }
        this.budget = budget;
        this.filter = Objects.requireNonNull(filter, "filter");
    }

    public TurnSearch(Engine engine, Evaluator evaluator, int budget) {
        this(engine, evaluator, budget, ActionFilter.NONE);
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
        return search(root, me, new Memory());
    }

    /// Like [#search(GameState, int)], keeping positions in `memory` for later searches of the same
    /// turn by the same player (every position reached in the turn compares to the same root:
    /// same round, same round wins).
    public Result search(GameState root, int me, Memory memory) {
        if (root.isOver() || root.activePlayer() != me) {
            throw new IllegalArgumentException("not a decision of player " + me);
        }
        var run = new Run(root, me, memory);
        var best = run.explore(root).best();
        return new Result(Optional.ofNullable(best.play()), Optional.ofNullable(best.pass()), run.nodes);
    }

    /// Positions searched during one turn, kept across that turn's searches. Not thread-safe; one
    /// per agent and turn.
    public static final class Memory {

        private final Map<Long, Entry> positions = new HashMap<>();
        private int searches;

        /// Positions kept so far.
        public int size() {
            return positions.size();
        }
    }

    private record Best(Line play, Line pass) {
    }

    /// A searched position: its best lines, whether its whole subtree was searched (no budget
    /// cut-off below it), and which search of the memory found it.
    private record Entry(Best best, boolean complete, int search) {
    }

    private final class Run {

        private final GameState root;
        private final int me;
        private final Memory memory;
        private final int search;
        private int nodes;

        Run(GameState root, int me, Memory memory) {
            this.root = root;
            this.me = me;
            this.memory = memory;
            this.search = ++memory.searches;
        }

        Entry explore(GameState state) {
            long key = state.searchKey();
            var cached = memory.positions.get(key);
            if (cached != null && (cached.search() == search || cached.complete())) {
                return cached;
            }
            boolean maximise = state.activePlayer() == me;
            boolean complete = true;
            Line play = null;
            Line pass = null;
            var legal = engine.legalActions(state);
            if (maximise) {
                legal = filter.apply(state, me, legal);
            }
            List<Action> actions = Branching.prune(state, legal);
            for (var action : actions) {
                var child = state.copy();
                engine.apply(child, action);
                nodes++;
                if (action instanceof Pass) {
                    pass = better(pass, leaf(child, action), maximise);
                } else if (isHorizon(child)) {
                    play = better(play, leaf(child, action), maximise);
                } else if (nodes >= budget) {
                    play = better(play, leaf(child, action), maximise);
                    complete = false;
                } else {
                    var below = explore(child);
                    complete &= below.complete();
                    if (below.best().play() != null) {
                        play = better(play, below.best().play().after(action), maximise);
                    }
                    if (below.best().pass() != null) {
                        pass = better(pass, below.best().pass().after(action), maximise);
                    }
                }
            }
            var entry = new Entry(new Best(play, pass), complete, search);
            memory.positions.put(key, entry);
            return entry;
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
