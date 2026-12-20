package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.LEO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.WITCHER_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsWayOfTheWitcherCards] (the Way of the Witcher set, ADR 0027). Ids: player 0's cards in the
/// order added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsWayOfTheWitcherCardsTest {

    @Test
    void erlandBoostsTheDeckAndWithAdrenalineGainsImmunity() {
        // p0: 0 erland, 1..4, deck 5 (1), 6 special | p1: 7
        var full = Given.state().hand(0, card(ERLAND_OF_LARVIK), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
                .deck(0, unit(5, 1), TestCards.special(6)).hand(1, unit(7, 1)).build();
        play(full, 0, Row.MELEE);
        assertEquals(2, full.power(5));
        assertFalse(full.hasStatus(0, Status.IMMUNITY), "four cards in hand");

        // p0: 0 erland, 1 | p1: 2
        var rush = Given.state().hand(0, card(ERLAND_OF_LARVIK), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(rush, 0, Row.MELEE);
        assertTrue(rush.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void erlandTakesTheDecksBoostsForHimself() {
        // p0: 0 erland melee, 1, deck 2 (1, boosted to 4), 3 (2) | p1: 4
        var state = Given.state().melee(0, card(ERLAND_OF_LARVIK)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 2))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(2, 4);
        order(state, 0);
        assertEquals(1, state.power(2));
        assertEquals(2, state.power(3));
        assertEquals(4 + 3, state.power(0));
    }

    @Test
    void archgriffinGoesBackIntoTheDeckWithItsBoost() {
        // p0: 0 archgriffin melee, 1, deck 2..6 | p1: 7 (20) melee, 8
        var state = Given.state().melee(0, card(ARCHGRIFFIN)).hand(0, unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1))
                .melee(1, unit(7, 20)).hand(1, unit(8, 1)).build();
        state.setPower(0, 9);
        apply(state, new Pass());
        apply(state, new Pass());
        assertTrue(state.zoneOf(0) == Zone.DECK || state.zoneOf(0) == Zone.HAND, "shuffled in, maybe drawn for round 2");
        assertEquals(9, state.power(0));
    }

    @Test
    void kaerSerenPlaysAGriffinWitcherOfChoiceAndBoostsTheDeck() {
        // p0: 0 kaer seren, 1 | p1: 2
        var state = Given.state().hand(0, card(KAER_SEREN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(GRIFFIN_WITCHER_ADEPT, GRIFFIN_WITCHER, GRIFFIN_WITCHER_MENTOR, GRIFFIN_WITCHER_RANGER),
                options(state));
        choose(state, GRIFFIN_WITCHER_MENTOR);
        choose(state, Row.MELEE.ordinal());
        assertEquals(GRIFFIN_WITCHER_MENTOR, state.def(state.cardAt(0, Zone.MELEE, 0)).id());

        // p0: 0 kaer seren ranged, 1, deck 2 (2) | p1: 3
        var boost = Given.state().ranged(0, card(KAER_SEREN)).hand(0, unit(1, 1)).deck(0, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        boost.setCharges(0, 1);
        order(boost, 0);
        choose(boost, 2);
        assertEquals(5, boost.power(2));
    }

    @Test
    void keldarSpawnsAStudentForEachSpecialAndWithAdrenalineEveryTurn() {
        // p0: 0 keldar melee, 1 swallow, 2..6 | p1: 7
        var full = Given.state().melee(0, card(KELDAR)).hand(0, card(SWALLOW), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1)).hand(1, unit(7, 1)).build();
        special(full, 1);
        choose(full, 0);
        assertEquals(List.of(WITCHER_STUDENT), List.of(full.def(full.cardAt(0, Zone.MELEE, 1)).id()));
        assertEquals(2, full.zoneSize(0, Zone.MELEE), "five cards in hand: no Adrenaline 4");

        // p0: 0 keldar melee, 1 swallow | p1: 2
        var rush = Given.state().melee(0, card(KELDAR)).hand(0, card(SWALLOW)).hand(1, unit(2, 1)).build();
        special(rush, 1);
        choose(rush, 0);
        assertEquals(3, rush.zoneSize(0, Zone.MELEE), "one for the special, one at the end of the turn");
    }

    @Test
    void griffinWitcherMentorDrawsTheTopUnitBoostedAndShufflesACardBack() {
        // p0: 0 mentor, 1..5, deck 6 (1), 7 special (top) | p1: 8
        var state = Given.state().hand(0, card(GRIFFIN_WITCHER_MENTOR), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1)).deck(0, unit(6, 1), TestCards.special(7)).hand(1, unit(8, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.HAND, state.zoneOf(6));
        assertEquals(2, state.power(6));
        assertEquals(List.of(1, 2, 3, 4, 5, 6), options(state));
        choose(state, 1);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(Zone.DECK, state.zoneOf(1));
    }

    @Test
    void griffinWitcherMentorWithAdrenalineDrawsTwo() {
        // p0: 0 mentor, 1, deck 2 (1), 3 (1) | p1: 4
        var state = Given.state().hand(0, card(GRIFFIN_WITCHER_MENTOR), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 2), List.of(state.power(2), state.power(3)));
        choose(state, 1);
        choose(state, 2);
        assertEquals(1, state.zoneSize(0, Zone.HAND));
    }

    @Test
    void griffinWitcherRangerCountsAnEnemyRowAndPassesItsBoostOn() {
        // p0: 0 ranger, 1 (3) melee, 2 | p1: 3, 4, 5 melee, 6 ranged, 7
        var state = Given.state().hand(0, card(GRIFFIN_WITCHER_RANGER), unit(2, 1)).melee(0, unit(1, 3))
                .melee(1, unit(3, 1), unit(4, 1), unit(5, 1)).ranged(1, unit(6, 1)).hand(1, unit(7, 1)).build();
        int ranger = 0;
        play(state, ranger, Row.MELEE);
        assertTrue(state.hasStatus(ranger, Status.ZEAL), "Formation on the melee row");
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(state));
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(1 + 3, state.power(ranger));
        order(state, ranger);
        int ally = state.cardAt(0, Zone.MELEE, 0);
        assertNotEquals(ranger, ally);
        choose(state, ally);
        assertEquals(3 + 3, state.power(ally));
        assertEquals(1, state.power(ranger));
    }

    @Test
    void griffinWitcherStrikesAndLocksItselfWithAdrenaline() {
        // p0: 0 griffin (melee), 1 | p1: 2 (5), 3
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(2, state.power(2));
        assertTrue(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void griffinWitcherWaitsWithAFullerHand() {
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER)).hand(0, unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 6);
        assertEquals(4, state.power(6));
        play(state, 1, Row.RANGED);
        assertFalse(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void targetPracticeSpawnsAStudentNextToWitchers() {
        var state = Given.state().hand(0, card(TARGET_PRACTICE)).melee(0, card(LEO)).hand(1, unit(2, 1)).build();
        special(state, 0);
        choose(state, 1);
        assertEquals(8, state.power(1));
        assertEquals(WITCHER_STUDENT, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
    }

    @Test
    void coenSharesHisBoostWithEqualUnits() {
        var state = Given.state().melee(0, card(COEN), unit(1, 5), unit(2, 4)).hand(0, unit(3, 1)).hand(1, unit(4, 1))
                .build();
        state.setCharges(0, 1);
        state.setPower(0, 5);
        order(state, 0);
        assertEquals(List.of(8, 4), powers(state, 1, 2));
    }

    @Test
    void griffinWitcherAdeptTurnsAWitcherIntoAnAdept() {
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER_ADEPT), card(LEO)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(GRIFFIN_WITCHER_ADEPT, state.def(1).id());
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }
}
