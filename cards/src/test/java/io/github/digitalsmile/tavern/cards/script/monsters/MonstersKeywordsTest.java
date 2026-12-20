package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters keyword helpers that no starter deck card exercises on its own (Dominance); Thrive
/// and Consume are covered through the cards in [MonstersStarterCardsTest].
class MonstersKeywordsTest {

    @Test
    void dominanceHoldsWithTheHighestUnitOrAShareOfATie() {
        // p0: 0 (5) melee, 1 | p1: 2 (5) ranged, 3
        var state = Given.state().melee(0, unit(0, 5)).hand(0, unit(1, 1)).ranged(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        assertTrue(MonstersKeywords.dominance(context(state, 0, 0)), "a tie counts");
        assertTrue(MonstersKeywords.dominance(context(state, 2, 1)));
        state.setPower(2, 7);
        assertFalse(MonstersKeywords.dominance(context(state, 0, 0)));
        assertTrue(MonstersKeywords.dominance(context(state, 2, 1)));
    }

    @Test
    void dominanceFailsOnAnEmptyBattlefield() {
        // p0: 0 | p1: 1
        var state = Given.state().hand(0, unit(0, 1)).hand(1, unit(1, 1)).build();
        assertFalse(MonstersKeywords.dominance(context(state, 0, 0)));
    }

    private static EffectContext context(GameState state, int self, int side) {
        return new EffectContext(state, self, side, Zone.MELEE, new ArrayList<Effect>());
    }
}
