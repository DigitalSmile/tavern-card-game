package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.GERALT_OF_RIVIA;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 9 (Infused).
@Tag("data")
class NeutralInfusedCardsTest {

    @Test
    void trialOfTheGrassesMakesAWitcherOrSparesOne() {
        // p0: 0 trial, 1 trial, 2 | p1: 3 (9) melee, 4 geralt (melee), 5, 6
        var state = Given.state().hand(0, card(TRIAL_OF_THE_GRASSES), card(TRIAL_OF_THE_GRASSES), unit(2, 1))
                .melee(1, unit(3, 9), card(GERALT_OF_RIVIA)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(13, state.power(3));
        assertTrue(state.hasCategory(3, "Witcher"));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(13, state.power(4), "a Witcher takes no damage");
        assertFalse(state.infused(4));

        // p0: 0 trial | p1: 1 (4) melee
        var weak = Given.state().hand(0, card(TRIAL_OF_THE_GRASSES), unit(2, 1)).melee(1, unit(3, 4)).hand(1, unit(4, 1))
                .build();
        special(weak, 0);
        choose(weak, 2);
        assertFalse(weak.zoneOf(2).isRow(), "6 damage destroyed it before the power was set");
    }

    @Test
    void taintedAleHurtsWhoeverBoostsTheTarget() {
        // p0: 0 ale (melee), 1 swallow, 2 | p1: 3 (8) melee, 4, 5
        var state = Given.state().melee(0, card(TAINTED_ALE)).hand(0, card(SWALLOW), unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 3);
        assertEquals(6, state.power(3));
        assertTrue((state.infusions(3) & 1 << Infusions.BOOST_PAIN) != 0);
        special(state, 1);
        choose(state, 3);
        assertEquals(11, state.power(3), "boost 6, then the infusion's 1 damage");
    }

    @Test
    void sangrealBoostsUntilBothPlayersPass() {
        // p0: 0 sangreal, 1 (3) melee | p1: 2 (20) melee, 3; player 1 passed
        var state = Given.state().hand(0, card(SANGREAL)).melee(0, unit(1, 3)).melee(1, unit(2, 20))
                .hand(1, unit(3, 1)).passed(1).build();
        state.addStatus(1, Status.LOCK);
        special(state, 0);
        choose(state, 1);
        assertFalse(state.hasStatus(1, Status.LOCK), "Purified first");
        assertEquals(3, state.roundScore(1, 0), "boosted to 15; the empty hand passed, both passed: 12 damage");
    }

    @Test
    void eltibaldCursesAnEnemyAndCursedCardsCutItsCooldown() {
        // p0: 0 eltibald (melee), 1, 2 | p1: 3 (6) melee, 4, 5
        var state = Given.state().melee(0, card(ELTIBALD)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 3);
        assertEquals(3, state.cooldown(0));
        play(state, 1, Row.MELEE);
        assertEquals(5, state.power(3), "the infused unit's opponent (Eltibald's side) played a card");
        play(state, 4, Row.MELEE);
        assertEquals(5, state.power(3), "its own side's plays don't hurt");
    }
}
