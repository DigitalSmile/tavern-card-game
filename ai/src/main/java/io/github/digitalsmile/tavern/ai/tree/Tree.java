package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

/// A search tree kept between the decisions of a match (ADR 0106): its root stands for one real state
/// of a round, and steps down the actions applied to it. A [TreeSearch] grows it, deciding or
/// pondering; the agent that keeps it steps it down what was played
/// ([#advance(GameState, Action, GameState)]).
public final class Tree {

    private Node root = new Node(Prior.NEUTRAL);
    private final int round;
    private long key;

    /// A new tree rooted at `state`.
    public Tree(GameState state) {
        round = state.round();
        key = state.searchKey();
    }

    /// The iterations its root has seen.
    public int visits() {
        return root.visits;
    }

    /// Whether its root stands for `state`.
    public boolean follows(GameState state) {
        return round == state.round() && key == state.searchKey();
    }

    /// Steps it down `action`, applied to `before` (its root's state) giving `after`. False when it did
    /// not stand for `before`, never tried the action, or the round ended: it is then of no more use.
    public boolean advance(GameState before, Action action, GameState after) {
        if (!follows(before) || after.isOver() || after.round() != round) {
            return false;
        }
        var child = root.children.get(ActionKey.of(before, before.activePlayer(), action));
        if (child == null) {
            return false;
        }
        root = child;
        key = after.searchKey();
        return true;
    }

    /// Its root node, which the search's iterations start from.
    Node root() {
        return root;
    }
}
