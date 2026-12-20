package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/// Rule-based mulligan of tier 1 (plan section 7).
///
/// A card's **keep value** is its provision cost (what the deck builder paid for it) plus
/// `powerWeight` × its power, minus `duplicatePenalty` if another copy is in hand. The
/// **replacement value** is the average keep value of the deck cards that may still be drawn
/// (not blacklisted). The player's own deck list is known to them; its order isn't read.
///
/// The policy mulligans the hand card with the lowest keep value while that value is more than
/// `margin` below the replacement value; otherwise it ends the mulligan.
///
/// @param powerWeight      weight of a point of base power
/// @param duplicatePenalty taken off a card with another copy in hand
/// @param margin           how much better the replacement must be on average
public record MulliganPolicy(double powerWeight, double duplicatePenalty, double margin) {

    public static final MulliganPolicy DEFAULT = new MulliganPolicy(0.25, 2, 0.5);

    /// The mulligan action of `me` among `legal`: a [Mulligan] of the card [#pick] chooses, or
    /// [EndMulligan].
    public Action choose(GameState state, int me, List<Action> legal) {
        var allowed = new ArrayList<Integer>();
        for (var action : legal) {
            if (action instanceof Mulligan(int id)) {
                allowed.add(id);
            }
        }
        var pick = pick(state, me, allowed);
        return pick.isPresent() ? new Mulligan(pick.getAsInt()) : new EndMulligan();
    }

    /// The hand card to mulligan, or empty to end the mulligan. Only cards in `allowed` (the
    /// instances the rules let `me` mulligan now) are considered.
    public OptionalInt pick(GameState state, int me, List<Integer> allowed) {
        if (allowed.isEmpty() || state.mulligansLeft(me) <= 0) {
            return OptionalInt.empty();
        }
        double replacement = replacementValue(state, me);
        int worst = -1;
        double worstValue = Double.MAX_VALUE;
        for (int id : allowed) {
            double value = keepValue(state, me, id);
            if (value < worstValue) {
                worst = id;
                worstValue = value;
            }
        }
        return worstValue < replacement - margin ? OptionalInt.of(worst) : OptionalInt.empty();
    }

    /// Keep value of the hand card `id`.
    public double keepValue(GameState state, int me, int id) {
        var def = state.def(id);
        double value = base(def);
        for (int other : state.cards(me, Zone.HAND)) {
            if (other != id && state.def(other).id() == def.id()) {
                return value - duplicatePenalty;
            }
        }
        return value;
    }

    /// Average base value of the deck cards that can replace a mulliganed card; 0 for none.
    public double replacementValue(GameState state, int me) {
        double sum = 0;
        int count = 0;
        for (int id : state.cards(me, Zone.DECK)) {
            var def = state.def(id);
            if (!state.isMulliganBlacklisted(me, def.id())) {
                sum += base(def);
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }

    private double base(CardDef def) {
        return def.provision() + powerWeight * def.power();
    }
}
