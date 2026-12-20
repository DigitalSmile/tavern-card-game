package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.OptionalInt;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// Rule-based pass decision of tier 1 (plan section 7), asked at the start of a turn while
/// passing is still legal. It reads only public information plus `projected`: the score margin
/// the best line that plays on would reach this turn (empty if no card can be played).
///
/// Rules, first match wins:
/// 1. Nothing to play → pass.
/// 2. **Opponent has passed:** ahead → pass (the round is won). Otherwise play if this turn
///    takes the lead, or if losing the round loses the match. Otherwise keep playing only while
///    the gap after this turn is small (at most `catchUp`) and more cards are left; else pass and
///    keep the cards.
/// 3. **Opponent can't answer** (no cards in hand) and I'm ahead → pass.
/// 4. **Opponent one round from the match** (or the last round): never pass with cards in hand;
///    losing this round loses the match.
/// 5. **Lead is safe enough:** ahead by at least `lead` points → pass; the opponent must spend
///    cards to win the round.
/// 6. **Up a round, far behind:** ahead on round wins and behind by more than `concede` after
///    this turn → pass and save cards for the last round.
/// 7. Otherwise play.
///
/// @param lead    lead (points) at which to pass while the opponent still plays
/// @param concede deficit (points, after this turn) at which a player up a round gives up the round
/// @param catchUp largest deficit after this turn worth chasing when the opponent has passed
public record PassPolicy(int lead, int concede, int catchUp) {

    /// Defaults for the 165-provision decks (docs/adr/0009).
    public static final PassPolicy DEFAULT = new PassPolicy(15, 20, 8);

    public PassPolicy {
        if (lead < 1 || concede < 0 || catchUp < 0) {
            throw new IllegalArgumentException("thresholds out of range");
        }
    }

    /// Whether `me` should pass now.
    public boolean shouldPass(GameState state, int me, OptionalInt projected) {
        if (projected.isEmpty()) {
            return true;
        }
        int opp = opponent(me);
        int margin = state.score(me) - state.score(opp);
        int after = projected.getAsInt();
        int hand = state.zoneSize(me, Zone.HAND);
        int toWin = state.rules().roundsToWin();
        if (state.hasPassed(opp)) {
            if (margin > 0) {
                return true;
            }
            if (after > 0 || state.roundWins(opp) == toWin - 1) {
                return false;
            }
            return -after > catchUp || hand <= 1;
        }
        if (state.zoneSize(opp, Zone.HAND) == 0 && margin > 0) {
            return true;
        }
        if (state.roundWins(opp) == toWin - 1 || state.round() == state.rules().maxRounds()) {
            return false;
        }
        if (margin >= lead) {
            return true;
        }
        return state.roundWins(me) > state.roundWins(opp) && -after > concede;
    }
}
