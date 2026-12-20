package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Plays his finisher only with last say or as his last card" (Grim), "His biggest finisher is
/// always his last card" (Hjort), ADR 0116: the finisher is read as the gold of the most provisions in
/// his hand, as [HoldBestGoldUntil] reads a win condition. It stays in hand until nothing else is left
/// there (two golds of the same provisions are both finishers) or, with `lastSay`, until the opponent
/// has passed.
///
/// @param lastSay whether the opponent's pass frees the finisher too
public record FinisherLast(boolean lastSay) implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (lastSay && state.hasPassed(opponent(me))) {
            return legal;
        }
        int best = -1;
        int finishers = 0;
        var hand = state.cards(me, Zone.HAND);
        for (int id : hand) {
            if (Plays.isGold(state, id)) {
                int provision = state.def(id).provision();
                if (provision > best) {
                    best = provision;
                    finishers = 1;
                } else if (provision == best) {
                    finishers++;
                }
            }
        }
        if (best < 0 || finishers == hand.length) {
            return legal;
        }
        int top = best;
        return Plays.withoutCards(legal, id -> Plays.isGold(state, id) && state.def(id).provision() == top);
    }
}
