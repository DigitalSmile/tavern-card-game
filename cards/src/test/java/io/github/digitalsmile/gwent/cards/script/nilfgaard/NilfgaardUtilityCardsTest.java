package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.BUHURT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 batch 6 (zone plays, Tactic synergies, Transform). Buhurt is a Tactic.
@Tag("data")
class NilfgaardUtilityCardsTest {

    @Test
    void experimentalRemedyPlaysABronzeEnemyUnitFromTheirGraveyard() {
        var state = Given.state().hand(0, card(EXPERIMENTAL_REMEDY), unit(1, 1)).graveyard(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(0, state.sideOf(2));
    }

    @Test
    void rotTosserLobsACowCarcassThatPoisonsAndDies() {
        // p0: 0 tosser (melee), 1 | p1: 2 (5), 3 (5) melee, 4, 5
        var state = Given.state().melee(0, card(ROT_TOSSER)).hand(0, unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, Row.MELEE.ordinal());
        int carcass = state.instanceCount() - 1;
        assertEquals(1, state.sideOf(carcass), "Disloyal");
        play(state, 1, Row.RANGED);
        // the carcass sits on player 1's side: its turn end comes with player 1's turn
        play(state, 4, Row.RANGED);
        assertTrue(state.hasStatus(3, Status.POISON));
        assertEquals(Zone.BANISHED, state.zoneOf(carcass), "Doomed");
    }

    @Test
    void fireScorpionAndHeftyHelgeRechargeOnTactics() {
        // p0: 0 scorpion, 1 helge (melee), 2 buhurt | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(FIRE_SCORPION), card(HEFTY_HELGE)).hand(0, card(BUHURT))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 2);
        choose(state, 3);
        choose(state, 0);
        assertEquals(List.of(1, 1), List.of(state.charges(0), state.charges(1)));
    }

    @Test
    void magneDivisionPlaysATacticFromHandAndDraws() {
        // p0: 0 magne, 1 buhurt (hand), 2 (1) melee; deck 3 | p1: 4 (1) melee, 5
        var state = Given.state().hand(0, card(MAGNE_DIVISION), card(BUHURT)).melee(0, unit(2, 1)).deck(0, unit(3, 1))
                .melee(1, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        choose(state, 4);
        choose(state, 2);
        assertEquals(List.of(10, 4), List.of(state.power(2), state.power(4)));
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void venendalEliteAndMenagerieKeeperReadTacticsInHand() {
        var elite = Given.state().hand(0, card(VENENDAL_ELITE), card(BUHURT), card(BUHURT)).hand(1, unit(3, 1)).build();
        play(elite, 0, Row.MELEE);
        assertEquals(6, elite.power(0));
        var keeper = Given.state().hand(0, card(MENAGERIE_KEEPER), card(BUHURT)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(keeper, 0, Row.MELEE);
        choose(keeper, 2);
        assertEquals(-2, keeper.vitality(2));
    }

    @Test
    void huntingPackCallsItsCopiesWhenAnEnemyHasAStatus() {
        var state = Given.state().hand(0, card(HUNTING_PACK)).deck(0, card(HUNTING_PACK), card(HUNTING_PACK))
                .melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.addStatus(3, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertEquals(3, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void viperWitcherAdeptGrowsWhenTheOpponentHasMoreDeck() {
        var state = Given.state().melee(0, card(VIPER_WITCHER_ADEPT)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .deck(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(5, state.power(0));
    }

    @Test
    void mennoPlaysATacticFromTheDeck() {
        var state = Given.state().hand(0, card(MENNO_COEHOORN)).melee(0, unit(1, 1)).deck(0, card(BUHURT))
                .melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 3);
        choose(state, 1);
        assertEquals(10, state.power(1));
    }

    @Test
    void serritAndAuckesWorkTogether() {
        var serrit = Given.state().hand(0, card(SERRIT), card(AUCKES)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(serrit, 0, Row.MELEE);
        choose(serrit, 2);
        assertEquals(5, serrit.power(2));
        // p1: 2 and 3 are copies (card id 7)
        var auckes = Given.state().hand(0, card(AUCKES), card(SERRIT)).melee(1, unit(7, 9), unit(7, 9))
                .hand(1, unit(4, 1)).build();
        play(auckes, 0, Row.MELEE);
        choose(auckes, 2);
        assertTrue(auckes.hasStatus(2, Status.LOCK) && auckes.hasStatus(3, Status.LOCK));
    }

    @Test
    void lethoKingslayerTakesAShapeButKeepsHisPower() {
        var state = Given.state().hand(0, card(LETHO_KINGSLAYER), unit(1, 1)).melee(1, card(SERRIT)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(SERRIT, state.def(0).id());
        assertEquals(4, state.power(0));
    }

    @Test
    void fercartPlaysASpecialAndMakesSpies() {
        // p0: 0 fercart, 1 buhurt | p1: 2 (1) melee, 3
        var state = Given.state().hand(0, card(FERCART), card(BUHURT)).melee(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        choose(state, 2);
        choose(state, 0);
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void slaveInfantryEnslavesAnAlly() {
        var state = Given.state().hand(0, card(SLAVE_INFANTRY)).melee(0, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(SLAVE_INFANTRY, state.def(1).id());
        assertEquals(5, state.power(1));
        assertFalse(Arrays.stream(state.cards(0, Zone.MELEE)).anyMatch(id -> state.def(id).id() == 1));
    }

    @Test
    void endTurnIsLegalWhenTheCarcassOrderRemains() {
        var state = Given.state().melee(0, card(ROT_TOSSER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(1, state.activePlayer());
    }
}
