package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;
import java.util.OptionalInt;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// The cheap policy that finishes a line from a new node to the search's horizon (ADR 0103):
///
/// - a choice is answered at random;
/// - after a card, the turn ends (no more Orders);
/// - otherwise the player passes when the [PassPolicy] says so with the strongest hand card as the
///   turn's projection, and else plays the hand card of the most points (power and armor; a
///   special counts its provisions), at its first legal place.
///
/// The searching player keeps to its filter here too.
final class Playout {

    private final PassPolicy pass;
    private final ActionFilter filter;

    Playout(PassPolicy pass, ActionFilter filter) {
        this.pass = pass;
        this.filter = filter;
    }

    /// The action `state`'s player takes; `legal` is the engine's list, `me` the searching player.
    Action choose(GameState state, List<Action> legal, int me, Pcg32 rng) {
        int player = state.activePlayer();
        var allowed = player == me ? filter.apply(state, me, legal) : legal;
        if (allowed.size() == 1) {
            return allowed.getFirst();
        }
        if (state.pendingChoice().isPresent()) {
            return allowed.get(rng.nextInt(allowed.size()));
        }
        Action best = null;
        int bestPoints = Integer.MIN_VALUE;
        boolean canPass = false;
        for (var action : allowed) {
            switch (action) {
                case EndTurn _ -> {
                    return action;
                }
                case Pass _ -> canPass = true;
                case PlayCard(int id, var _, int _) -> {
                    int points = state.power(id) + state.armor(id);
                    if (points > bestPoints) {
                        best = action;
                        bestPoints = points;
                    }
                }
                case PlaySpecial(int id) -> {
                    int points = state.def(id).provision();
                    if (points > bestPoints) {
                        best = action;
                        bestPoints = points;
                    }
                }
                default -> {
                }
            }
        }
        if (canPass) {
            var projected = best == null ? OptionalInt.empty()
                    : OptionalInt.of(state.score(player) - state.score(opponent(player)) + bestPoints);
            if (best == null || state.zoneSize(player, Zone.HAND) == 0 || pass.shouldPass(state, player, projected)) {
                return new Pass();
            }
        }
        return best != null ? best : allowed.get(rng.nextInt(allowed.size()));
    }
}
