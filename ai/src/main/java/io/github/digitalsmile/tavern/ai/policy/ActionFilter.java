package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// Hard rules on what a player may do (game-flow 2.1, ADR 0099): a Character's Signature rules and
/// the Flaws that leave actions out. The agent filters the legal actions before it chooses, and the
/// turn search filters them at every decision of the player's own.
///
/// A filter reads only what its player may know: the public state and the player's own hand. It
/// returns a subset of `legal` in its order; [#apply] makes sure a player is never left without an
/// action.
@FunctionalInterface
public interface ActionFilter {

    /// Lets everything through: tier 1 without a Character.
    ActionFilter NONE = (state, me, legal) -> legal;

    /// The actions of `legal` (all of them legal for `me`, who is to act in `state`) this rule allows.
    List<Action> allow(GameState state, int me, List<Action> legal);

    /// What this filter allows of `legal`, or `legal` itself when it would allow nothing.
    default List<Action> apply(GameState state, int me, List<Action> legal) {
        var allowed = allow(state, me, legal);
        return allowed.isEmpty() ? legal : allowed;
    }

    /// This filter, then `next` on what it allowed; each step keeps at least one action.
    default ActionFilter then(ActionFilter next) {
        Objects.requireNonNull(next, "next");
        return (state, me, legal) -> next.apply(state, me, apply(state, me, legal));
    }

    /// The filters in turn; [#NONE] for none.
    static ActionFilter all(List<? extends ActionFilter> filters) {
        ActionFilter combined = NONE;
        for (var filter : filters) {
            combined = combined.then(filter);
        }
        return combined;
    }
}
