package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersThronebreakerCards.GLUSTYWORP;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersThronebreakerCards.KELTULLIS;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.GERNICHORAS_FRUIT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Thronebreaker set and the Gernichora's Fruit (slice 3b, ADR 0112). Ids:
/// player 0's cards in the order added, then player 1's. Playing a card ends the turn, so a turn-end
/// ability is reached by playing a filler.
@Tag("data")
class MonstersThronebreakerCardsTest {

    @Test
    void keltullisDestroysTheLowestUnitOnTheSideWithMoreUnits() {
        // p0: 0 keltullis melee, 1 | p1: 2 (3) melee, 3 (2) melee, 4 (1) ranged, 5
        var given = Given.state().melee(0, card(KELTULLIS)).hand(0, unit(1, 4))
                .melee(1, unit(2, 3), unit(3, 2)).ranged(1, unit(4, 1)).hand(1, unit(5, 1));
        var more = given.build();
        play(more, 1, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, more.zoneOf(4), "2 units against 3");
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(more.zoneOf(2), more.zoneOf(3)));

        var tie = given.build();
        tie.moveCard(4, 1, Zone.HAND);
        play(tie, 1, Row.RANGED);
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(tie.zoneOf(2), tie.zoneOf(3)), "2 against 2");
    }

    @Test
    void keltullisCountsItsOwnSideAndActsOnlyOnTheMeleeRow() {
        // p0: 0 keltullis melee, 1 (1) melee, 2 (5) | p1: 3 (4) melee, 4
        var given = Given.state().melee(0, card(KELTULLIS), unit(1, 1)).hand(0, unit(2, 5))
                .melee(1, unit(3, 4)).hand(1, unit(4, 1));
        var own = given.build();
        play(own, 2, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, own.zoneOf(1), "its own side has more units");
        assertEquals(Zone.MELEE, own.zoneOf(3));

        var ranged = given.build();
        ranged.moveCard(0, 0, Zone.RANGED);
        play(ranged, 2, Row.RANGED);
        assertEquals(Zone.MELEE, ranged.zoneOf(1));
    }

    @Test
    void glustyworpDestroysEveryOnePowerUnitAndGrowsByTwoForEach() {
        // p0: 0 glustyworp, 1 (1) melee, 2 (2) melee | p1: 3 (1) melee, 4 (1) ranged, 5 (3) ranged, 6
        var state = Given.state().hand(0, card(GLUSTYWORP)).melee(0, unit(1, 1), unit(2, 2))
                .melee(1, unit(3, 1)).ranged(1, unit(4, 1), unit(5, 3)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.MELEE, Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.RANGED),
                List.of(state.zoneOf(1), state.zoneOf(2), state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        assertEquals(card(GLUSTYWORP).power() + 6, state.power(0));
    }

    @Test
    void gernichorasFruitIsDoomedAndThrives() {
        // p0: 0 fruit melee, 1 (2), 2 | p1: 3
        var state = Given.state().hand(0, card(GERNICHORAS_FRUIT), unit(1, 2), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DOOMED));
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(card(GERNICHORAS_FRUIT).power() + 1, state.power(0));
    }
}
