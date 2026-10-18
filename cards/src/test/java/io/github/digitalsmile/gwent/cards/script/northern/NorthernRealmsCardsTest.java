package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.event.Event.CardSpawned;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Given/when/then per card. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NorthernRealmsCardsTest {

    @Test
    void sergeantFormationOnMeleeGivesZealAndThreeCharges() {
        // p0: 0 (1) board, 1 sergeant, 2 | p1: 3
        var state = Given.state().melee(0, unit(1, 1)).hand(0, card(KAEDWENI_SERGEANT), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.hasStatus(1, Status.ZEAL));
        for (int i = 0; i < 3; i++) {
            order(state, 1);
            choose(state, 0);
        }
        assertEquals(4, state.power(0));
        assertEquals(1, state.activePlayer(), "charges spent: the turn ended");
    }

    @Test
    void formationOnRangedBoostsSelfInstead() {
        var state = Given.state().hand(0, card(KAEDWENI_SERGEANT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(6, state.power(0));
        assertFalse(state.hasStatus(0, Status.ZEAL));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void sileDamagesOnDeployAndOnceByOrder() {
        // p0: 0 sile, 1, 2 | p1: 3 (9), 4, 5
        var state = Given.state().hand(0, card(SILE_DE_TANSARVILLE), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(5, state.power(3));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void margaritaLocksWithZeal() {
        var state = Given.state().hand(0, card(MARGARITA_LAUX_ANTILLE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void nennekeBoostsOnlyFromTheRangedRow() {
        var melee = Given.state().hand(0, card(NENNEKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(1, melee.activePlayer(), "Order (Ranged) on the melee row is not usable");

        var ranged = Given.state().hand(0, card(NENNEKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        order(ranged, 0);
        choose(ranged, 2);
        assertEquals(4, ranged.power(2));
        assertEquals(3, ranged.charges(0));
    }

    @Test
    void ballistaDeploysThenOrdersNextTurn() {
        // p0: 0 ballista, 1, 2 | p1: 3 (5), 4, 5
        var state = Given.state().hand(0, card(BALLISTA), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(4, state.power(3));
        assertEquals(1, state.activePlayer());
        play(state, 4, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(3, 4), options(state));
        choose(state, 3);
        assertEquals(2, state.power(3));
    }

    @Test
    void fieldMedicBoostsItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).hand(0, card(FIELD_MEDIC), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(List.of(1, 3), List.of(state.power(0), state.power(1)));
    }

    @Test
    void maulerOrdersOnlyFromTheMeleeRow() {
        // p0: 0 mauler (melee), 1 mauler (ranged), 2 | p1: 3 (5), 4
        var state = Given.state().melee(0, card(AEDIRNIAN_MAULER)).ranged(0, card(AEDIRNIAN_MAULER)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        assertTrue(canUseOrder(state, 0));
        assertFalse(canUseOrder(state, 1));
        order(state, 0);
        choose(state, 3);
        assertEquals(3, state.power(3));
    }

    @Test
    void kaedweniKnightBoostsItself() {
        var state = Given.state().hand(0, card(KAEDWENI_KNIGHT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0));
    }

    @Test
    void landsknechtDamagesThreeWhenInspired() {
        // p0: 0 landsknecht (melee: Zeal), 1 | p1: 2 (9), 3
        var state = Given.state().hand(0, card(LYRIAN_LANDSKNECHT), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        state.setPower(0, 5);
        order(state, 0);
        choose(state, 2);
        assertEquals(6, state.power(2));
    }

    @Test
    void royalGuardsBoostAndArmorWhenInspired() {
        // p0: 0 (1) board, 1 guards, 2 | p1: 3
        var state = Given.state().melee(0, unit(1, 1)).hand(0, card(RADOVIDS_ROYAL_GUARDS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        order(state, 1);
        choose(state, 0);
        assertEquals(List.of(3, 0), List.of(state.power(0), state.armor(0)), "not inspired: boost only");

        var inspired = Given.state().melee(0, unit(1, 1)).hand(0, card(RADOVIDS_ROYAL_GUARDS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(inspired, 1, Row.MELEE);
        inspired.setPower(1, 9);
        order(inspired, 1);
        choose(inspired, 0);
        assertEquals(List.of(3, 2), List.of(inspired.power(0), inspired.armor(0)));
    }

    @Test
    void artificerGivesAShield() {
        var state = Given.state().melee(0, unit(1, 1)).hand(0, card(CINTRIAN_ARTIFICER), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        order(state, 1);
        choose(state, 0);
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void immortalCavalrySpawnsAShieldedBaseCopy() {
        var state = Given.state().hand(0, card(IMMORTAL_CAVALRY), unit(1, 1)).hand(1, unit(2, 1)).build();
        var events = play(state, 0, Row.RANGED);
        int copy = state.instanceCount() - 1;
        assertTrue(events.contains(new CardSpawned(copy, IMMORTAL_CAVALRY, 0, Row.RANGED, 1)));
        assertEquals(Zone.RANGED, state.zoneOf(copy));
        assertTrue(state.hasStatus(copy, Status.SHIELD));
        assertEquals(4, state.power(copy));
    }
}
