package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsInfusedCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 9 (Infused).
@Tag("data")
class NorthernRealmsInfusedCardsTest {

    @Test
    void knightErrantFollowsItsNeighboursAndShieldsThemAtGraceNine() {
        // p0: 0 (boosted 4), 1 knight-errant, 2 (damaged 1), 3 | p1: 4
        var state = Given.state().melee(0, unit(1, 3), card(KNIGHT_ERRANT), unit(3, 3)).hand(0, unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.setPower(0, 4);
        state.setPower(2, 1);
        play(state, 3, Row.RANGED);
        assertEquals(List.of(3, 0), List.of(state.power(1), state.armor(1)),
                "+1 for the boosted neighbour, 1 damage for the damaged one (taken by its armor)");

        // p0: 0, 1 knight-errant (8), 2 | ...
        var graced = Given.state().melee(0, unit(1, 3), card(KNIGHT_ERRANT), unit(3, 3)).hand(0, unit(4, 1))
                .hand(1, unit(5, 1)).build();
        graced.setPower(1, 8);
        graced.setPower(0, 4);
        play(graced, 3, Row.RANGED);
        assertEquals(9, graced.power(1));
        assertTrue(graced.hasStatus(0, Status.SHIELD) && graced.hasStatus(2, Status.SHIELD), "Grace 9");
        assertTrue((graced.infusions(0) & 1 << Infusions.SHIELD_GUARD) != 0);
    }

    @Test
    void squireBoostsTheNextUnitAndDrillsAKnight() {
        // p0: 0 squire (melee), 1 cintrian knight, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(SQUIRE)).hand(0, card(CINTRIAN_KNIGHT), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        play(state, 1, Row.MELEE);
        assertEquals(8, state.power(1), "3 + 2, the drill at the end of the turn, then its Grace 6: +2");
        assertEquals(0, state.counter(0), "the boost was used up");
        play(state, 3, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(1, state.power(2), "only the next unit");
        assertEquals(9, state.power(1), "drilled again at the end of the turn");
    }
}
