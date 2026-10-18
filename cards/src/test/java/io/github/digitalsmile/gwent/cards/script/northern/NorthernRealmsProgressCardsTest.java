package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.DATA;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_ELITE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REINFORCED_TREBUCHET;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsProgressCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.BATTERING_RAM;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 8 (Patience, Counter, evolve, Scenarios). Board units built by
/// `Given` have no charges; tests that need an Order or Patience set them.
@Tag("data")
class NorthernRealmsProgressCardsTest {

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
    void keiraPlaysUniqueBronzeSpellsFromTheGraveyardAndDoomsThem() {
        // p0: 0 keira (melee), graveyard 1 tremors, 2 tremors, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(KEIRA_METZ))
                .graveyard(0, card(STAMMELFORDS_TREMORS), card(STAMMELFORDS_TREMORS)).hand(0, unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        state.setCounter(0, 2);
        order(state, 0);
        assertEquals(4, state.power(4), "two copies of one Spell: played once");
        assertEquals(1, state.zoneSize(0, Zone.BANISHED));
        assertEquals(1, state.zoneSize(0, Zone.GRAVEYARD));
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

    @Test
    void viraxasResetsAnAlliedOrderAndTheKingBoostsSoldiers() {
        // p0: 0 prince (melee), 1 student (melee, spent), 2 vanilla (melee), 3 | p1: 4
        var state = Given.state().melee(0, card(VIRAXAS_PRINCE), card(BAN_ARD_STUDENT), unit(2, 1))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "allied non-Neutral units with an Order, without itself");
        choose(state, 1);
        assertEquals(1, state.charges(1));

        // p0: 0 king, 1 elite | p1: 2, 3
        var king = Given.state().hand(0, card(VIRAXAS_KING), card(REDANIAN_ELITE)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(king, 0, Row.RANGED);
        assertTrue(king.hasStatus(0, Status.VEIL));
        assertEquals(8, king.power(0), "Formation on the ranged row");
        play(king, 2, Row.MELEE);
        play(king, 1, Row.MELEE);
        assertEquals(8, king.power(1), "Elite 1 + Deploy 6 + King 1");
    }

    @Test
    void viraxasEvolvesFromTheHandAtTheStartOfTheNextRounds() {
        var state = Given.state().hand(0, card(VIRAXAS_PRINCE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .passed(1).build();
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(VIRAXAS_OUTCAST, state.def(0).id());

        assertEquals(VIRAXAS_KING, nextRound(Given.state().hand(0, card(VIRAXAS_OUTCAST), unit(1, 1))).def(0).id(),
                "Devotion: no Neutral card in the starting deck");
        assertEquals(VIRAXAS_OUTCAST, nextRound(Given.state().hand(0, card(VIRAXAS_OUTCAST), card(STAMMELFORDS_TREMORS)))
                .def(0).id(), "a Neutral card breaks Devotion");
    }

    /// Ends round 2 with a win for player 1, which starts round 3.
    private static GameState nextRound(Given given) {
        var state = given.melee(1, unit(2, 5)).hand(1, unit(3, 1)).round(2, 0).passed(1).build();
        apply(state, new Pass());
        assertEquals(3, state.round());
        return state;
    }

    @Test
    void siegeSpawnsItsStoryWithEachSiegeEngineAndEnds() {
        // p0: 0 siege, 1 battering ram, 2 trebuchet | p1: 3 (30) melee, 4, 5, 6
        var state = Given.state().hand(0, card(SIEGE), card(BATTERING_RAM), card(REINFORCED_TREBUCHET))
                .melee(1, unit(3, 30)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(REINFORCED_TREBUCHET, state.def(state.cardAt(0, Zone.RANGED, 0)).id(), "Prologue");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(1, state.counter(0));
        assertEquals(BATTERING_RAM, state.def(state.cardAt(0, Zone.RANGED, 1)).id(), "Chapter 1");
        play(state, 5, Row.MELEE);
        int before = state.power(3) + state.power(4) + state.power(5);
        play(state, 2, Row.RANGED);
        assertTrue(state.power(3) + state.power(4) + state.power(5) < before, "Chapter 2: Bombardment");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story is over");
    }

    @Test
    void damselSummonsAKnightAndItsFirstChapterBoostsAroundGrace() {
        // p0: 0 damsel, deck 1 cintrian knight | p1: 2
        var state = Given.state().hand(0, card(DAMSEL_IN_DISTRESS)).deck(0, card(CINTRIAN_KNIGHT)).hand(1, unit(2, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(1), "Prologue: Summon a bronze Knight");

        // p0: 0 damsel (chapter 1), 1 knight (5), 2 (melee), 3 aretuza student (ranged) | p1: 4
        var graced = Given.state().melee(0, card(DAMSEL_IN_DISTRESS), card(CINTRIAN_KNIGHT), unit(2, 1))
                .ranged(0, card(ARETUZA_STUDENT)).hand(1, unit(4, 1)).build();
        graced.setCounter(0, 1);
        graced.setPower(1, 5);
        graced.setCharges(3, 1);
        graced.setCounter(3, 1);
        order(graced, 3);
        choose(graced, 1);
        assertEquals(8, graced.power(1), "boost 1, Grace 6: boost self by 2");
        assertEquals(3, graced.power(2), "Chapter 1: the Grace unit's neighbour gets 2");
    }
}
