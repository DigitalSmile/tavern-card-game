package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.function.IntPredicate;

/// What the Monsters Characters' rules (ADR 0116) ask of a position, beside [Plays].
final class MonstersPlays {

    private MonstersPlays() {
    }

    /// How many of `me`'s hand cards `test` holds for.
    static int inHand(GameState state, int me, IntPredicate test) {
        int count = 0;
        for (int id : state.cards(me, Zone.HAND)) {
            count += test.test(id) ? 1 : 0;
        }
        return count;
    }

    /// How many units stand on `side`'s row `zone`.
    static int unitsOn(GameState state, int side, Zone zone) {
        int count = 0;
        for (int id : state.cards(side, zone)) {
            count += state.def(id).type() == CardType.UNIT ? 1 : 0;
        }
        return count;
    }
}
