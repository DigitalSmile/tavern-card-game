package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.row;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ASSASSINATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.EMISSARY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.HENRY_VAR_ATTRE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 batch 7 (the Imperial Formation starter deck and friends).
@Tag("data")
class NilfgaardStarterCardsTest {

    @Test
    void imperialFormationBoostsAndSwapsTwoAlliesAndArmorsSoldiers() {
        // p0: 0 daerlan, 1 (melee), 2 (ranged), 3 | p1: 4
        var state = Given.state().leader(0, card(IMPERIAL_FORMATION)).melee(0, card(DAERLAN_SOLDIER), unit(1, 1))
                .ranged(0, unit(2, 1)).hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(state.leaderInstance(0), 4);
        leader(state);
        choose(state, 0);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 2);
        assertEquals(List.of(2, 1), row(state, 0, Row.MELEE));
        assertEquals(List.of(0), row(state, 0, Row.RANGED));
        assertEquals(List.of(3, 1, 2), List.of(state.power(0), state.power(1), state.power(2)));
        assertEquals(List.of(1, 0), List.of(state.armor(0), state.armor(2)), "only the Soldier gets armor");
        var lonely = Given.state().leader(0, card(IMPERIAL_FORMATION)).melee(0, card(DAERLAN_SOLDIER))
                .hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        lonely.setCharges(lonely.leaderInstance(0), 4);
        leader(lonely);
        choose(lonely, 0);
        assertTrue(lonely.pendingChoice().isEmpty(), "one ally: no second question");
        assertEquals(List.of(3, 1), List.of(lonely.power(0), lonely.armor(0)));
    }

    @Test
    void daerlanSoldiersDoubleAtTheStartOfTheGame() {
        var deck = StarterDecks.NILFGAARD.deck(DATA.pool());
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 11, deck, deck)).state();
        long daerlans = IntStream.range(0, state.instanceCount())
                .filter(id -> state.owner(id) == 1 && state.def(id).id() == DAERLAN_SOLDIER).count();
        assertEquals(4, daerlans, "2 in the list, 1 spawned copy each");
    }

    @Test
    void daerlanSoldierCallsItsCopiesWhenYouControlASoldier() {
        // p0: 0 daerlan, 1 recruit (melee); deck 2, 3 | p1: 4
        var state = Given.state().hand(0, card(DAERLAN_SOLDIER)).melee(0, card(RECRUIT))
                .deck(0, card(DAERLAN_SOLDIER), card(DAERLAN_SOLDIER)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(4, state.zoneSize(0, Zone.MELEE));
        var alone = Given.state().hand(0, card(DAERLAN_SOLDIER)).deck(0, card(DAERLAN_SOLDIER)).hand(1, unit(2, 1))
                .build();
        play(alone, 0, Row.MELEE);
        assertEquals(1, alone.zoneSize(0, Zone.MELEE));
    }

    @Test
    void vicovaroNoviceDrawsThenPutsACardOnTop() {
        // p0: 0 novice, 1; deck 2 | p1: 3
        var state = Given.state().hand(0, card(VICOVARO_NOVICE), unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(1, state.cardAt(0, Zone.DECK, 0));
        assertEquals(Zone.HAND, state.zoneOf(2));
    }

    @Test
    void albrichRewardsBeingPutOnTop() {
        // p0: 0 novice, 1 albrich, 2 (melee); deck 3 | p1: 4
        var state = Given.state().hand(0, card(VICOVARO_NOVICE), card(ALBRICH)).melee(0, unit(2, 1)).deck(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(5, state.power(1));
        assertEquals(1 + 5 + 2, state.score(0), "a random ally got 2");
    }

    @Test
    void slaveHunterHitsHarderNextToSoldiersAndCopiesAUnitLeftAtOne() {
        // p0: 0 recruit (melee), 1 hunter | p1: 2 (3), 3
        var state = Given.state().melee(0, card(RECRUIT)).hand(0, card(SLAVE_HUNTER)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 2);
        var melee = row(state, 0, Row.MELEE);
        assertEquals(3, melee.size());
        int copy = melee.get(2);
        assertEquals(List.of(2, 1), List.of(state.def(copy).id(), state.power(copy)));
        assertTrue(state.hasStatus(copy, Status.LOCK));
    }

    @Test
    void albaPikemanStartsEmptyGainsChargesAndThenArmor() {
        // p0: 0, 1 pikeman, 2 (melee), 3 | p1: 4 (melee), 5
        var state = Given.state().melee(0, unit(0, 1), card(ALBA_PIKEMAN), unit(2, 1)).hand(0, unit(3, 1), unit(4, 1))
                .melee(1, unit(5, 5)).hand(1, unit(6, 1), unit(7, 1)).build();
        assertFalse(canUseOrder(state, 1), "Charges: 0");
        play(state, 3, Row.RANGED);
        assertEquals(1, state.charges(1));
        play(state, 6, Row.RANGED);
        order(state, 1);
        choose(state, 5);
        assertEquals(-1, state.vitality(5));
        var full = Given.state().melee(0, unit(0, 1), card(ALBA_PIKEMAN), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        full.setCharges(1, 3);
        play(full, 3, Row.RANGED);
        apply(full, new EndTurn());
        assertEquals(List.of(3, 1), List.of(full.charges(1), full.armor(1)));
        var flanking = Given.state().melee(0, card(ALBA_PIKEMAN), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(flanking, 2, Row.RANGED);
        assertEquals(2, flanking.charges(0), "Flanking on melee: the turn end ran twice");
    }

    @Test
    void ointmentBoostsAndTriggersABronzeSoldiersTurnEnd() {
        // p0: 0 ointment, 1, 2 pikeman, 3 (melee) | p1: 4
        var state = Given.state().hand(0, card(OINTMENT)).melee(0, unit(1, 1), card(ALBA_PIKEMAN), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(List.of(9, 1), List.of(state.power(2), state.charges(2)), "its turn end ran once");
        apply(state, new EndTurn());
        assertEquals(2, state.charges(2), "then once more at the real turn end");
    }

    @Test
    void vrygheffTriggersTheTurnEndsOfTwoBronzeSoldiers() {
        // p0: 0 pikeman, 1 vrygheff, 2 pikeman (melee), 3 | p1: 4
        var state = Given.state().melee(0, card(ALBA_PIKEMAN), card(VRYGHEFF), card(ALBA_PIKEMAN)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        assertEquals(List.of(0, 2), options(state));
        choose(state, 0);
        choose(state, 2);
        assertEquals(List.of(1, 1), List.of(state.charges(0), state.charges(2)));
    }

    @Test
    void shilardWeakensTheBestUnitInTheOpponentsHand() {
        var state = Given.state().hand(0, card(SHILARD_FITZ_OESTERLEN)).hand(1, unit(1, 9), unit(2, 4)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 4), List.of(state.power(1), state.power(2)));
    }

    @Test
    void joachimPlaysTheTopNonDisloyalUnitFromTheDeckBoostedBy8() {
        // p0: 0 joachim; deck 1 (bottom), 2 emissary (top) | p1: 3
        var state = Given.state().hand(0, card(JOACHIM_DE_WETT)).deck(0, unit(1, 3), card(EMISSARY)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.sideOf(0), "Disloyal");
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(Zone.MELEE, 0, 11), List.of(state.zoneOf(1), state.sideOf(1), state.power(1)));
        assertEquals(Zone.DECK, state.zoneOf(2));
    }

    @Test
    void alchemistSwapsThePowerOfTwoAllies() {
        var state = Given.state().hand(0, card(ALCHEMIST)).melee(0, unit(1, 2), unit(2, 9)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(List.of(9, 2), List.of(state.power(1), state.power(2)));
    }

    @Test
    void kingslayerRevealsAndBanishesTheOpponentsTopCard() {
        var state = Given.state().hand(0, card(KINGSLAYER)).deck(1, unit(1, 1), unit(2, 5)).hand(1, unit(3, 1)).build();
        var events = play(state, 0, Row.MELEE);
        assertTrue(events.contains(new CardRevealed(2, 2, 1)));
        assertEquals(List.of(Zone.DECK, Zone.BANISHED), List.of(state.zoneOf(1), state.zoneOf(2)));
    }

    @Test
    void imperialGolemTakesThePowerOfTheTopEnemyDeckUnit() {
        var state = Given.state().hand(0, card(IMPERIAL_GOLEM)).deck(1, unit(1, 4), card(ASSASSINATION))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(9, state.power(0));
    }

    @Test
    void xarthisiusGrowsFromADeckUnitOrPlaysASpecial() {
        var unitDeck = Given.state().hand(0, card(XARTHISIUS)).deck(0, unit(1, 4)).hand(1, unit(2, 1)).build();
        play(unitDeck, 0, Row.MELEE);
        assertEquals(9, unitDeck.power(0));
        assertEquals(Zone.DECK, unitDeck.zoneOf(1));
        // p0: 0 xarthisius; deck 1 assassination | p1: 2 (9)
        // p0: 0 xarthisius, 1; deck 2 assassination | p1: 3 (9), 4
        var specialDeck = Given.state().hand(0, card(XARTHISIUS), unit(1, 1)).deck(0, card(ASSASSINATION))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        play(specialDeck, 0, Row.MELEE);
        choose(specialDeck, 3);
        assertEquals(Zone.GRAVEYARD, specialDeck.zoneOf(2));
        assertEquals(3, specialDeck.power(3));
    }

    @Test
    void coupDeGraceCopiesWhatItKillsOrAnySpy() {
        // p0: 0 coup, 1 | p1: 2 (3), 3
        var kill = Given.state().hand(0, card(COUP_DE_GRACE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        special(kill, 0);
        choose(kill, 2);
        choose(kill, Row.MELEE.ordinal());
        int copy = kill.cardAt(0, Zone.MELEE, 0);
        assertEquals(2, kill.def(copy).id());
        var spy = Given.state().hand(0, card(COUP_DE_GRACE), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        spy.addStatus(2, Status.SPYING);
        special(spy, 0);
        choose(spy, 2);
        choose(spy, Row.MELEE.ordinal());
        assertEquals(1, spy.zoneSize(0, Zone.MELEE), "Conspiracy: the Deathblow always triggers");
    }

    @Test
    void coupDeGraceEchoesIntoTheNextRoundOnce() {
        // p0: 0 coup (graveyard), 1 (melee), 2; deck 3, 4, 5 | p1: 6 (melee); deck 7, 8, 9
        var state = Given.state().graveyard(0, card(COUP_DE_GRACE)).melee(0, unit(1, 5)).hand(0, unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1)).melee(1, unit(6, 1)).deck(1, unit(7, 1), unit(8, 1), unit(9, 1))
                .passed(1).build();
        apply(state, new Pass());
        assertEquals(Zone.HAND, state.zoneOf(0));
        assertTrue(state.doomedOffBoard(0));
    }

    @Test
    void henryTradesNewLegendariesBetweenTheHands() {
        // p0 (Nilfgaard): 0 henry, 1 | p1 (Northern Realms): 2
        var state = Given.state().leader(0, card(IMPERIAL_FORMATION)).hand(0, card(HENRY_VAR_ATTRE), unit(1, 1))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        var first = options(state);
        first.forEach(id -> assertEquals(List.of(Faction.NILFGAARD, Rarity.LEGENDARY),
                List.of(DATA.pool().require(id).faction(), DATA.pool().require(id).rarity())));
        choose(state, first.getFirst());
        assertEquals(first.getFirst(), (Integer) state.def(state.cardAt(1, Zone.HAND, 1)).id());
        assertEquals(first.size() - 1, state.zoneSize(1, Zone.DECK));
        var second = options(state);
        second.forEach(id -> assertEquals(Faction.NORTHERN_REALMS, DATA.pool().require(id).faction()));
        choose(state, second.getFirst());
        assertEquals(second.getFirst(), (Integer) state.def(state.cardAt(0, Zone.HAND, 1)).id());
        assertEquals(second.size() - 1, state.zoneSize(0, Zone.DECK));
        assertFalse(state.pendingChoice().isPresent());
    }
}
