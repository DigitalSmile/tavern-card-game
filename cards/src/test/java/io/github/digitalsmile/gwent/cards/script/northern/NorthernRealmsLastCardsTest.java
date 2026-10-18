package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsBaseSetCards.RONVID_THE_INCESSANT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.ILDIKO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_ENVOY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCursedToadCards.REAVER_HUNTERS;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsPriceOfPowerCards.TISSAIA_DE_VRIES;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUroborosCards.KING_DEMAVEND_III;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 22 (the last in-scope cards, ADR 0034). Ids: player 0's cards in
/// the order added, then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NorthernRealmsLastCardsTest {

    @Test
    void ronvidReturnsFromTheGraveyardWhenASoldierIsPlayed() {
        // p0: graveyard 0 ronvid, 1 reaver hunters, 2 | p1: 3
        var state = Given.state().graveyard(0, card(RONVID_THE_INCESSANT)).hand(0, card(REAVER_HUNTERS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.zoneOf(0).isRow());
        assertEquals(0, state.sideOf(0));

        // p0: 0 ronvid, 1 | p1: 2
        var deploy = Given.state().hand(0, card(RONVID_THE_INCESSANT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(deploy, 0, Row.MELEE);
        assertEquals(1 + 5, deploy.power(0));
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

    @Test
    void tissaiaResetsTheOrdersOfMagesUsedThisTurn() {
        // p0: 0 ildiko, 1 (2) melee, 2 tissaia, 3 | p1: 4
        var state = Given.state().melee(0, card(ILDIKO), unit(1, 2)).hand(0, card(TISSAIA_DE_VRIES), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(0, state.charges(0));
        play(state, 2, Row.RANGED);
        assertEquals(1, state.activePlayer());
        assertEquals(1, state.charges(0));
    }

    @Test
    void kingDemavendBanishesThreeAndPlaysCopiesOfThem() {
        // p0: 0 demavend, 1, deck 2, 3, 4, 5 | p1: 6, 7
        var state = Given.state().hand(0, card(KING_DEMAVEND_III), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 2), unit(4, 1), unit(5, 1)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED, Zone.BANISHED, Zone.DECK),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        assertEquals(List.of(2, 3, 4), state.remembered(0));
        play(state, 6, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 3);
        choose(state, Row.RANGED.ordinal());
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(List.of(3, 2), List.of(state.def(copy).id(), state.power(copy)));
        assertEquals(List.of(2, 4), state.remembered(0));
    }
}
