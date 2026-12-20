package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BATTERING_RAM;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.REINFORCED_TREBUCHET;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsMerchantsOfOfirCards] (the Merchants of Ofir set, ADR 0033). Ids: player 0's cards in the
/// order added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsMerchantsOfOfirCardsTest {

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

    @Test
    void boilingOilPurifiesTheVictimsNeighbours() {
        // p0: 0 oil, 1 | p1: 2 (3) locked, 3 (5), 4 (4) poisoned, 5
        var state = Given.state().hand(0, card(BOILING_OIL), unit(1, 1)).melee(1, unit(2, 3), unit(3, 5), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.addStatus(4, Status.POISON);
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(0, 0), List.of(state.statuses(2), state.statuses(4)));
    }

    @Test
    void warElephantTramplesItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 5), card(WAR_ELEPHANT), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        assertEquals(List.of(1, 16, 1), powers(state, 0, 1, 2));
        assertFalse(canUseOrder(state, 1), "Cooldown: 6");
    }

    @Test
    void warElephantWithACrewOnlyGrows() {
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(WAR_ELEPHANT), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        assertEquals(List.of(1, 16, 1), powers(state, 0, 1, 2));
    }

    @Test
    void carroballistaShootsFromTheRangedRowAndArmorsWithACrew() {
        // p0: 0 elite, 1 carroballista, 2 elite (ranged), 3 | p1: 4 (9) melee, 5
        var state = Given.state().ranged(0, card(REDANIAN_ELITE), card(CARROBALLISTA), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 4);
        assertEquals(7, state.power(4));
        play(state, 3, Row.MELEE);
        assertEquals(1, state.armor(1));
    }

    @Test
    void warChariotBleedsFromMeleeAndCombinesWithACrew() {
        // p0: 0 elite, 1 chariot, 2 elite (melee), 3 | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(WAR_CHARIOT), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 4);
        choose(state, 4);
        assertEquals(-4, state.vitality(4));
        assertEquals(Zone.RANGED, state.zoneOf(4));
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
    void immortalsRegainTheirShieldAtTurnEnd() {
        var state = Given.state().melee(0, card(IMMORTALS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void engineeringSolutionBoostsAndShields() {
        var state = Given.state().melee(0, card(ENGINEERING_SOLUTION), unit(1, 2)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }
}
