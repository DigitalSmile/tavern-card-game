package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardThronebreakerCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/// Tests of [NilfgaardThronebreakerCards] (the Thronebreaker set, ADR 0032). Ids: player 0's cards in the order added,
/// then player 1's.
@Tag("data")
class NilfgaardThronebreakerCardsTest {

    @Test
    void isbelKeepsOneTopCardAndGivesTheOtherAway() {
        // p0: 0 isbel ranged, 1, deck 2, 3 (top) | p1: deck 4, 5
        var state = Given.state().ranged(0, card(ISBEL_OF_HAGGE)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 2))
                .deck(1, unit(4, 7)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(3, 4), options(state));
        choose(state, 4);
        assertEquals(List.of(Zone.HAND, 0, Zone.HAND, 1), List.of(state.zoneOf(4), state.owner(4), state.zoneOf(3),
                state.owner(3)));
    }

    @Test
    void isbelNeedsTheRangedRowAndRoomInTheOpponentsHand() {
        // p0: 0 isbel melee, 1 | p1: 2
        var melee = Given.state().melee(0, card(ISBEL_OF_HAGGE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        melee.setCharges(0, 1);
        assertFalse(canUseOrder(melee, 0));

        // p0: 0 isbel ranged, 1 | p1: a full hand
        var full = Given.state().ranged(0, card(ISBEL_OF_HAGGE)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1),
                        unit(10, 1), unit(11, 1)).build();
        full.setCharges(0, 1);
        assertFalse(canUseOrder(full, 0));
    }

    @Test
    void traheaernMillsOneOfTheOpponentsTopThree() {
        // p0: 0 traheaern, 1 | p1: deck 2, 3, 4, 5 (top), 6
        var state = Given.state().hand(0, card(TRAHEAERN_VAR_VDYFFIR), unit(1, 1))
                .deck(1, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(5, 4, 3), options(state));
        choose(state, 4);
        assertEquals(List.of(Zone.GRAVEYARD, 1), List.of(state.zoneOf(4), state.sideOf(4)));
    }
}
