package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.ARETUZA_ADEPT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.HUBERT_REJK;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsPriceOfPowerCards] (the Price of Power set, ADR 0029). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsPriceOfPowerCardsTest {

    @Test
    void castingContestBoostsAndRearmsABronzeOrder() {
        // p0: 0 contest, 1, 2 ballista melee | p1: 3 (9) melee, 4
        var state = Given.state().hand(0, card(CASTING_CONTEST), unit(1, 1)).melee(0, card(BALLISTA))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setCharges(2, 0);
        special(state, 0);
        choose(state, 2);
        assertEquals(state.def(2).power() + 5, state.power(2));
        assertTrue(state.hasStatus(2, Status.ZEAL));
        assertTrue(canUseOrder(state, 2), "its Order is back");
    }

    @Test
    void chapterOfWizardsRemembersTheRunewordMageAndCopiesIt() {
        // p0: 0 chapter, 1, 2 | p1: 3
        var state = Given.state().hand(0, card(CHAPTER_OF_WIZARDS), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        int mage = options(state).getFirst();
        choose(state, mage);
        choose(state, Row.MELEE.ordinal());
        assertEquals(mage, state.counter(0), "the Runeword Mage was a bronze allied Mage play");
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        order(state, 0);
        assertEquals(mage, state.def(state.cardAt(0, Zone.RANGED, 1)).id());
    }

    @Test
    void raffardsVengeanceFiresWhenItsCrewGrows() {
        // p0: 0 commando melee, 1 raffard melee, 2 commando, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(BLUE_STRIPES_COMMANDO), card(RAFFARDS_VENGEANCE))
                .hand(0, card(BLUE_STRIPES_COMMANDO), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(3, state.power(4), "two Soldiers around it: Crew");
    }

    @Test
    void raffardsVengeancePlaysABronzeFromTheHandAndDraws() {
        // p0: 0 raffard melee, 1 commando, 2, deck 3 | p1: 4
        var state = Given.state().melee(0, card(RAFFARDS_VENGEANCE)).hand(0, card(BLUE_STRIPES_COMMANDO), unit(2, 1))
                .deck(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(Zone.HAND, state.zoneOf(3));
        assertEquals(5, state.cooldown(0));
    }

    @Test
    void banArdStudentGrowsOnTheMeleeRowOnlyAndDamagesByItsPatience() {
        // p0: 0 student (melee), 1 student (ranged), 2, 3 | p1: 4 (9) melee, 5, 6
        var state = Given.state().melee(0, card(BAN_ARD_STUDENT)).ranged(0, card(BAN_ARD_STUDENT))
                .hand(0, unit(2, 1), unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        play(state, 2, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(List.of(1, 0), List.of(state.counter(0), state.counter(1)));
        play(state, 5, Row.MELEE);
        order(state, 0);
        choose(state, 4);
        assertEquals(8, state.power(4));
    }

    @Test
    void aretuzaStudentBoostsByItsPatienceAndTheAdeptHearsAlliedPatienceOnly() {
        // p0: 0 student (ranged), 1 adept (melee), 2, 3 | p1: 4 student (ranged), 5, 6
        var state = Given.state().ranged(0, card(ARETUZA_STUDENT)).melee(0, card(ARETUZA_ADEPT))
                .hand(0, unit(2, 1), unit(3, 1)).ranged(1, card(ARETUZA_STUDENT)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(4, 1);
        play(state, 2, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(1, state.counter(0));
        assertEquals(5, state.power(1), "allied Patience triggered");
        play(state, 5, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(5, state.power(1), "the enemy's Patience doesn't count");
        order(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
    }

    @Test
    void gerhartCreatesASpellCostingItsPatienceValue() {
        for (int patience = 0; patience <= 1; patience++) {
            var state = Given.state().melee(0, card(GERHART_OF_AELLE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
            state.setCharges(0, 1);
            state.setCounter(0, patience);
            order(state, 0);
            var offers = options(state);
            assertFalse(offers.isEmpty());
            for (int cardId : offers) {
                var def = DATA.pool().require(cardId);
                assertEquals(4 + patience, def.provision(), "offer " + cardId);
                assertTrue(def.categories().contains("Spell"), "offer " + cardId);
            }
        }
    }

    @Test
    void istreddDrawsBoostsAndShufflesTheSameNumberBack() {
        // p0: 0 istredd (melee), 1, deck 2 (3), 3 tremors (top) | p1: 4
        var state = Given.state().melee(0, card(ISTREDD)).hand(0, unit(1, 1))
                .deck(0, unit(2, 3), card(STAMMELFORDS_TREMORS)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setCounter(0, 1);
        order(state, 0);
        assertEquals(7, state.power(0), "drew a special: boost self");
        assertEquals(4, state.power(2), "drew a unit: boost it");
        choose(state, 1);
        choose(state, 3);
        assertEquals(List.of(2), List.of(state.cardAt(0, Zone.HAND, 0)));
        assertEquals(2, state.zoneSize(0, Zone.DECK));
    }

    @Test
    void leticiaRaisesThePatienceOfAlliesAtTheEndOfTheTurn() {
        // p0: 0 leticia (ranged), 1 student (melee), 2 mage (melee, spent), 3 student | p1: 4
        var state = Given.state().ranged(0, card(LETICIA_CHARBONNEAU)).melee(0, card(BAN_ARD_STUDENT), card(MEDITATING_MAGE))
                .hand(0, card(BAN_ARD_STUDENT)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        state.setCounter(0, 2);
        order(state, 0);
        assertEquals(0, state.counter(1), "nothing before the end of the turn");
        play(state, 3, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(3, state.counter(1), "Leticia's value 1 + 2 instead of 1");
        assertEquals(3, state.counter(2), "a spent Order is unused this turn too");
        assertEquals(3, state.counter(3), "a unit played after her Order");
        assertEquals(2, state.counter(0), "Leticia used her Order");
    }

    @Test
    void practiceMakesPerfectSwapsAMageAndBoostsByThePatienceUnitsPlayed() {
        // p0: 0 practice, 1 aretuza student (melee), graveyard 2 ban ard, deck 3 ban ard | p1: 4
        var state = Given.state().hand(0, card(PRACTICE_MAKES_PERFECT)).melee(0, card(ARETUZA_STUDENT))
                .graveyard(0, card(BAN_ARD_STUDENT)).deck(0, card(BAN_ARD_STUDENT)).hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 1);
        assertEquals(Zone.DECK, state.zoneOf(1));
        choose(state, Row.MELEE.ordinal());
        int played = state.cardAt(0, Zone.MELEE, 0);
        assertTrue(played == 1 || played == 3);
        assertEquals(5, state.power(played), "one Patience unit played before: the one in the graveyard");
    }

    @Test
    void alumniGainsZealAndUsesTheStudentsHighestPatience() {
        // p0: 0 alumni, graveyard 1 ban ard (4), deck 2 aretuza (5), 3 | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(ALUMNI)).graveyard(0, card(BAN_ARD_STUDENT)).deck(0, card(ARETUZA_STUDENT))
                .hand(0, unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCounter(1, 4);
        state.setCounter(2, 5);
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        order(state, 0);
        choose(state, 4);
        assertEquals(5, state.power(4), "the Ban Ard value from the melee row");
    }

    @Test
    void meditatingMageGainsVitalityAndResilienceWhenBonded() {
        // p0: 0 mage, 1 mage (melee), 2 | p1: 3
        var state = Given.state().melee(0, card(MEDITATING_MAGE), card(MEDITATING_MAGE)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setCounter(0, 2);
        order(state, 0);
        assertEquals(2, state.vitality(0));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void hubertCountsDownOrdersFromTheDeckAndSummonsHimself() {
        // p0: 0 student (melee), deck 1 hubert, 2 | p1: 3
        var state = Given.state().melee(0, card(BAN_ARD_STUDENT)).deck(0, card(HUBERT_REJK)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setCounter(1, 8);
        var copy = state.copy();
        order(copy, 0);
        assertEquals(List.of(9, Zone.DECK), List.of(copy.counter(1), copy.zoneOf(1)));
        state.setCounter(1, 9);
        order(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(1), "the last Counter removed");
    }
}
