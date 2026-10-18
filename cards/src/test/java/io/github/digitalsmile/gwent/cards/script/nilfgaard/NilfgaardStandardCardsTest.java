package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.LEO;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.STANDARD_BEARER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 batch 5 (existing primitives).
@Tag("data")
class NilfgaardStandardCardsTest {

    @Test
    void mangonelHitsHarderNextToSpies() {
        // p0: 0 mangonel (hand), 1 | p1: 2 spy, 3 (9), 4 spy melee, 5
        var state = Given.state().hand(0, card(MANGONEL), unit(1, 1)).melee(1, unit(2, 1), unit(3, 9), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(4, Status.SPYING);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(6, state.power(3));
        assertEquals(1, state.charges(0));
    }

    @Test
    void assassinationIsWeakerNextToLoyalUnits() {
        // p1: 2 (1) spy, 3 (9), 4 (1)
        var state = Given.state().hand(0, card(ASSASSINATION), unit(1, 1)).melee(1, unit(2, 1), unit(3, 9), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        special(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));
    }

    @Test
    void tourneyJoustHurtsEnemiesAndShieldsAllies() {
        // p0: 0 joust, 1 joust, 2 (2) melee | p1: 3 (9) shielded, 4, 5
        var state = Given.state().hand(0, card(TOURNEY_JOUST), card(TOURNEY_JOUST)).melee(0, unit(2, 2))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.addStatus(3, Status.SHIELD);
        special(state, 0);
        choose(state, 3);
        assertEquals(5, state.power(3));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 2);
        assertEquals(6, state.power(2));
        assertTrue(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void toussaintoisKnightErrantHitsBigUnitsForFour() {
        var state = Given.state().hand(0, card(TOUSSAINTOIS_KNIGHT_ERRANT), unit(1, 1)).melee(1, unit(2, 6), unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(2, state.power(2));
    }

    @Test
    void battlePreparationFavoursSoldiers() {
        // p0: 0 prep, 1 standard bearer (Soldier) melee | p1: 2
        var state = Given.state().hand(0, card(BATTLE_PREPARATION)).melee(0, card(STANDARD_BEARER)).hand(1, unit(2, 1))
                .build();
        int base = state.power(1);
        special(state, 0);
        choose(state, 1);
        assertEquals(base + 6, state.power(1));
        assertEquals(2, state.armor(1));
    }

    @Test
    void nauzicaaSergeantPlaysBattlePreparationAfterLosingARound() {
        // p0: 0 sergeant, 1 (1) melee | p1: 2 | player 1 has won a round
        var state = Given.state().hand(0, card(NAUZICAA_SERGEANT)).melee(0, unit(1, 1)).hand(1, unit(2, 1))
                .roundWins(0, 1).round(2, 0).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(5, state.power(1));
        var fresh = Given.state().hand(0, card(NAUZICAA_SERGEANT)).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(fresh, 0, Row.MELEE);
        assertTrue(fresh.pendingChoice().isEmpty());
    }

    @Test
    void buhurtBoostsAnEnemyThenAnAlly() {
        var state = Given.state().hand(0, card(BUHURT), unit(1, 1)).melee(0, unit(2, 1)).melee(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        choose(state, 2);
        assertEquals(List.of(10, 4), List.of(state.power(2), state.power(3)));
    }

    @Test
    void ceallachPurifiesHisRow() {
        // p0: 0 ceallach, 1 (1) melee locked, 2 (1) ranged locked | p1: 3
        var state = Given.state().hand(0, card(CEALLACH_DYFFRYN)).melee(0, unit(1, 1)).ranged(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.addStatus(1, Status.LOCK);
        state.addStatus(2, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertFalse(state.hasStatus(1, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void treasonMakesASpyThatHurtsItsNeighbours() {
        var state = Given.state().hand(0, card(TREASON), unit(1, 1)).melee(1, unit(2, 9), unit(3, 4), unit(4, 9))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.SPYING));
        assertEquals(List.of(5, 5), List.of(state.power(2), state.power(4)));
    }

    @Test
    void leoBonhartDestroysBigUnitsOrWitchers() {
        var melee = Given.state().hand(0, card(LEO_BONHART), unit(1, 1)).melee(1, unit(2, 9), unit(3, 8))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2), options(melee));
        var ranged = Given.state().hand(0, card(LEO_BONHART), unit(1, 1)).melee(1, card(LEO), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));
    }

    @Test
    void rainfarnBoostsAnAllyByHisNewNeighbours() {
        // p0: 0 rainfarn, 1 (1) melee | p1: 2 (4), 3 (5) melee, 4
        var state = Given.state().hand(0, card(RAINFARN_OF_ATTRE)).melee(0, unit(1, 1)).melee(1, unit(2, 4), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        // the Harness plays at index 1 (the size of player 0's row): between the 4 and the 5
        choose(state, 1);
        assertEquals(10, state.power(1));
        assertEquals(1, state.sideOf(0));
    }

    @Test
    void vreemdeBoostsASoldierAndItsCopies() {
        var state = Given.state().hand(0, card(VREEMDE)).melee(0, card(STANDARD_BEARER), card(STANDARD_BEARER))
                .hand(1, unit(3, 1)).build();
        int base = state.power(1);
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(base + 2, base + 2), List.of(state.power(1), state.power(2)));
    }

    @Test
    void vivienneSetsPowerToProvisionCost() {
        var state = Given.state().hand(0, card(VIVIENNE_DE_TABRIS), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(4, state.power(2));
    }

    @Test
    void philippeEscalatesWithTheTargetsStatuses() {
        // p0: 0 philippe (melee), 1 | p1: 2 plain, 3 one status, 4 two statuses, 5
        var state = Given.state().melee(0, card(PHILIPPE_VAN_MOORLEHEM)).hand(0, unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 9), unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, -1);
        state.addStatus(3, Status.SHIELD);
        state.addStatus(4, Status.SHIELD);
        state.addStatus(4, Status.VEIL);
        order(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.DOOMED));
        for (int target : List.of(3, 4)) {
            var fresh = Given.state().melee(0, card(PHILIPPE_VAN_MOORLEHEM)).hand(0, unit(1, 1))
                    .melee(1, unit(2, 9), unit(3, 9), unit(4, 9)).hand(1, unit(5, 1)).build();
            fresh.setCharges(0, -1);
            fresh.addStatus(3, Status.SHIELD);
            fresh.addStatus(4, Status.SHIELD);
            fresh.addStatus(4, Status.LOCK);
            order(fresh, 0);
            choose(fresh, target);
            assertTrue(fresh.hasStatus(target, target == 3 ? Status.LOCK : Status.POISON));
        }
    }
}
