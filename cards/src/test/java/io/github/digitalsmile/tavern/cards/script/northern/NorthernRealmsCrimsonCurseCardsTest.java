package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsCrimsonCurseCards] (the Crimson Curse set, ADR 0024). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsCrimsonCurseCardsTest {

    @Test
    void queenAdaliaPlaysAShieldedCopyOfABronzeFromTheHand() {
        // p0: 0 adalia, 1 commando, 2 swallow | p1: 3
        var state = Given.state().hand(0, card(QUEEN_ADALIA), card(BLUE_STRIPES_COMMANDO), card(SWALLOW))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state), "bronze non-Neutral units");
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(copy).id());
        assertTrue(state.hasStatus(copy, Status.SHIELD));
        assertEquals(Zone.HAND, state.zoneOf(1), "the original stays");
    }

    @Test
    void windhalmGrowsBehindItsShieldAndRegainsOneAtGraceTen() {
        // p0: 0 windhalm melee, 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(WINDHALM_OF_ATTRE)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.addStatus(0, Status.SHIELD);
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "below Grace 10");
        play(state, 1, Row.MELEE);
        assertEquals(6, state.power(0));
        state.removeStatus(0, Status.SHIELD);
        state.setPower(0, 10);
        play(state, 3, Row.MELEE);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        assertTrue(state.hasStatus(0, Status.SHIELD));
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
    void cintrianKnightGracesThenGainsVitalityOnAKill() {
        // p0: 0 knight (power 6 in hand), 1 | p1: 2 (2), 3
        var state = Given.state().hand(0, card(CINTRIAN_KNIGHT), unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        state.setPower(0, 6);
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0), "Grace 6 on entering");
        choose(state, 2);
        // Deathblow: Vitality (2), then the turn ends and it ticks once
        assertEquals(9, state.power(0));
        assertEquals(1, state.vitality(0));
    }

    @Test
    void cintrianEnchantressGivesMoreVitalityWhenBonded() {
        // p0: 0 enchantress, 1 (2) melee, 2 | p1: 3
        var lone = Given.state().hand(0, card(CINTRIAN_ENCHANTRESS)).melee(0, unit(1, 2)).hand(1, unit(3, 1)).build();
        play(lone, 0, Row.RANGED);
        choose(lone, 1);
        // the turn ends after the play: one tick
        assertEquals(1, lone.vitality(1));
        // p0: 0 enchantress (hand), 1 enchantress (melee) | p1: 2
        var bonded = Given.state().hand(0, card(CINTRIAN_ENCHANTRESS)).melee(0, card(CINTRIAN_ENCHANTRESS))
                .hand(1, unit(2, 1)).build();
        play(bonded, 0, Row.RANGED);
        choose(bonded, 1);
        assertEquals(3, bonded.vitality(1));
    }

    @Test
    void cintrianRoyalGuardCountsItsBrothers() {
        var state = Given.state().hand(0, card(CINTRIAN_ROYAL_GUARD)).melee(0, card(CINTRIAN_ROYAL_GUARD))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0));
    }

    @Test
    void kingRoegnerFeedsOnShields() {
        var state = Given.state().hand(0, card(KING_ROEGNER)).melee(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.addStatus(1, Status.SHIELD);
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        assertEquals(10, state.power(0));
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void princeAnseisDamagesOrDuelsWhenInspired() {
        var plain = Given.state().melee(0, card(PRINCE_ANSEIS)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        plain.setCharges(0, 1);
        order(plain, 0);
        choose(plain, 2);
        assertEquals(5, plain.power(2));
        var inspired = Given.state().melee(0, card(PRINCE_ANSEIS)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        inspired.setCharges(0, 1);
        inspired.setPower(0, 10);
        order(inspired, 0);
        choose(inspired, 2);
        assertEquals(Zone.GRAVEYARD, inspired.zoneOf(2));
    }

    @Test
    void vissegerdGainsChargesPerBoostedAlly() {
        var state = Given.state().hand(0, card(VISSEGERD)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setPower(1, 4);
        state.setPower(2, 4);
        play(state, 0, Row.MELEE);
        assertEquals(3, state.charges(0));
    }

    @Test
    void coodcoodakPurifiesItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 1), card(COODCOODAK)).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(1, 1);
        state.addStatus(0, Status.LOCK);
        order(state, 1);
        assertFalse(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void knighthoodPlaysAKnightAndBoostsItPerKnight() {
        // p0: 0 knighthood, 1, deck 2 (not a Knight), 3 kaedweni knight (Human, Soldier, Knight) | p1: 4
        var state = Given.state().hand(0, card(KNIGHTHOOD), unit(1, 1)).deck(0, unit(2, 2), card(KAEDWENI_KNIGHT))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(9, state.power(3), "5 + 3 own Deploy + 1 for the one Knight");
    }

    @Test
    void cintrianEnvoyMayPutOneOfThreeRandomCardsOnTop() {
        // p0: 0 envoy melee, 1, deck 2..6 | p1: 7
        var state = Given.state().melee(0, card(CINTRIAN_ENVOY)).hand(0, unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1)).hand(1, unit(7, 1)).build();
        state.setCharges(0, -1);
        var declined = state.copy();
        order(state, 0);
        var offered = options(state);
        assertEquals(4, offered.size());
        assertEquals(PendingChoice.DECLINE, offered.getLast());
        int picked = offered.getFirst();
        choose(state, picked);
        assertEquals(picked, state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1));
        assertTrue(state.remembered(0).isEmpty());

        var before = declined.cards(0, Zone.DECK);
        order(declined, 0);
        choose(declined, PendingChoice.DECLINE);
        assertTrue(Arrays.equals(before, declined.cards(0, Zone.DECK)));
        assertTrue(declined.remembered(0).isEmpty());
    }
}
