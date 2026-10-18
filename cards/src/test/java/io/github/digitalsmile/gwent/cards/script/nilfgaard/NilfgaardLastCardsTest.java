package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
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
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards.COMBAT_ENGINEER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCursedToadCards.PROPHET;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCursedToadCards.TORRES_VAR_EMREIS_FOUNDER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCursedToadCards.TORRES_VAR_EMREIS_HIGHEST_PRIEST;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.ARTAUD_TERRANOVA;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.VILGEFORTZ_RENEGADE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUroborosCards.HENRY_VAR_ATTRE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.FIRE_SCORPION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VYPPER;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 22 (the last in-scope cards, ADR 0034). Ids: player 0's cards in the order
/// added, then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NilfgaardLastCardsTest {

    @Test
    void combatEngineerChargesMachinesEverywhere() {
        // p0: 0 engineer, 1 scorpion hand, deck 2 scorpion, 3 scorpion melee | p1: 4
        var state = Given.state().hand(0, card(COMBAT_ENGINEER), card(FIRE_SCORPION)).deck(0, card(FIRE_SCORPION))
                .melee(0, card(FIRE_SCORPION)).hand(1, unit(4, 1)).build();
        state.setCharges(3, 1);
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 1, 2), List.of(state.bankedCharges(1), state.bankedCharges(2), state.charges(3)));
    }

    @Test
    void vypperMovesToTheOpponentsGraveyardAtTheEndOfTheRound() {
        // p0: 0 vypper melee, 1 | p1: 2 (passed)
        var state = Given.state().melee(0, card(VYPPER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(List.of(Zone.GRAVEYARD, 1, 1), List.of(state.zoneOf(0), state.sideOf(0), state.owner(0)));
    }

    @Test
    void vypperEatsTheCheapestCardThenReturnsAsASpy() {
        // p0: 0 | p1: graveyard 1 vypper, 2 (cost 5), 3 (cost 4), 4
        var state = Given.state().hand(0, unit(0, 1)).graveyard(1, card(VYPPER),
                unit(2, 1, Faction.NILFGAARD, CardColor.BRONZE, 5), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1))
                .turnOf(1).build();
        play(state, 4, Row.MELEE);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.BANISHED), List.of(state.zoneOf(2), state.zoneOf(3)));

        // p0: 0 | p1: graveyard 1 vypper, 2
        var alone = Given.state().hand(0, unit(0, 1)).graveyard(1, card(VYPPER)).hand(1, unit(2, 1), unit(3, 1))
                .turnOf(1).build();
        play(alone, 2, Row.MELEE);
        assertEquals(0, alone.sideOf(1));
        assertTrue(alone.zoneOf(1).isRow());
        assertTrue(alone.hasStatus(1, Status.SPYING) && alone.hasStatus(1, Status.DOOMED));
    }

    @Test
    void artaudReplaysAUnitHisSideGaveSpyingTo() {
        // p0: 0 artaud, 1 | p1: 2 (spied by p0) melee, 3
        var state = Given.state().hand(0, card(ARTAUD_TERRANOVA), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        state.recordSpying(0, 2);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(2, state.def(state.cardAt(0, Zone.RANGED, 0)).id());
    }

    @Test
    void vilgefortzSwapsAGraveyardCardWithAHandCard() {
        // p0: 0 vilgefortz, 1 | p1: graveyard 2, 3
        var state = Given.state().hand(0, card(VILGEFORTZ_RENEGADE), unit(1, 1)).graveyard(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(List.of(Zone.HAND, 0, Zone.GRAVEYARD, 1), List.of(state.zoneOf(2), state.owner(2),
                state.zoneOf(1), state.owner(1)));
    }

    @Test
    void prophetLocksTheEnemyHandUntilTheFirstLockedPlay() {
        // p0: 0 prophet, 1, 2, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(PROPHET), unit(1, 1), unit(2, 1), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(7 - 2, state.power(0));
        assertEquals(List.of(Status.LOCK.bit(), Status.LOCK.bit()), List.of(state.pendingStatuses(4), state.pendingStatuses(5)));
        play(state, 4, Row.MELEE);
        assertTrue(state.hasStatus(4, Status.LOCK));
        assertEquals(0, state.pendingStatuses(5));

        // p0: 0 prophet, 1 | p1: 2
        var adrenaline = Given.state().hand(0, card(PROPHET), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(adrenaline, 0, Row.MELEE);
        assertTrue(adrenaline.hasStatus(0, Status.LOCK));
        assertEquals(0, adrenaline.pendingStatuses(2));
    }

    @Test
    void torresSpiesOnTheEnemyDeckAndCopiesIt() {
        // p0: 0 torres, 1 | p1: deck 2 (cost 4), 3 (cost 11), 4
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_FOUNDER), unit(1, 1))
                .deck(1, unit(2, 1), unit(3, 1, Faction.NILFGAARD, CardColor.GOLD, 11)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Status.SPYING.bit(), state.pendingStatuses(2));
        assertEquals(2, state.def(state.cardAt(0, Zone.DECK, 0)).id());
        assertEquals(1 + 6, state.power(0));
    }

    @Test
    void torresBanishesUpToThreeStartingCards() {
        // p0: 0 torres melee, 1, deck 2, 3 | p1: 4
        var state = Given.state().melee(0, card(TORRES_VAR_EMREIS_FOUNDER)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2, 3, PendingChoice.DECLINE), options(state));
        choose(state, 2);
        choose(state, PendingChoice.DECLINE);
        assertEquals(List.of(Zone.BANISHED, Zone.DECK), List.of(state.zoneOf(2), state.zoneOf(3)));
    }

    @Test
    void torresEvolvesAfterAWonRound() {
        // p0: 0 torres, 1, 2 (5) melee | p1: 3 (3) melee, 4 (passed)
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_FOUNDER), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(TORRES_VAR_EMREIS_HIGHEST_PRIEST, state.def(0).id());
    }

    @Test
    void theHighestPriestReturnsANewAllyAndPlaysACard() {
        // p0: 0 priest, 1, 2 | p1: 3; then 8, an ally not from the starting deck
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_HIGHEST_PRIEST), unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        int ally = state.addInstance(unit(9, 3), 0, Zone.MELEE);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(ally), options(state));
        choose(state, ally);
        assertEquals(List.of(Zone.HAND, 5), List.of(state.zoneOf(ally), state.power(ally)));
        assertTrue(state.doomedOffBoard(ally));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
    }

    @Test
    void theHighestPriestCreatesAnEnemyBronzeWithoutATarget() {
        // p0: 0 priest, 1 | p1: 2
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_HIGHEST_PRIEST), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        int picked = options(state).getFirst();
        var def = DATA.pool().require(picked);
        assertEquals(List.of(Faction.NORTHERN_REALMS, CardColor.BRONZE, CardType.UNIT), List.of(def.faction(),
                def.color(), def.type()));
        choose(state, picked);
        choose(state, Row.RANGED.ordinal());
        int created = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(def.power() + 2, state.power(created));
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
