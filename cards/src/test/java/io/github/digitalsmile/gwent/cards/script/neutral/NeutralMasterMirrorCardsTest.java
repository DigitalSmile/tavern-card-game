package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMasterMirrorCards.*;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.OFFERING;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 21 (the Master Mirror set, ADR 0033). Ids: player 0's cards in the order
/// added, then player 1's.
@Tag("data")
class NeutralMasterMirrorCardsTest {

    @Test
    void masterMirrorTurnsTheLeftmostHandCardIntoANewLegendaryOfTheFaction() {
        // p0: 0 mirror, 1, 2 | p1: 3
        var state = Given.state().hand(0, card(MASTER_MIRROR), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        var def = state.def(1);
        assertEquals(List.of(Rarity.LEGENDARY, Faction.NORTHERN_REALMS), List.of(def.rarity(), def.faction()));
        assertEquals(2, state.def(2).id());
    }

    @Test
    void masterMirrorRepeatsWhenTheRightmostHandCardIsPlayed() {
        // p0: 0 mirror melee, 1, 2, 3 | p1: 4, 5
        var rightmost = Given.state().melee(0, card(MASTER_MIRROR)).hand(0, unit(1, 1), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        var leftmost = rightmost.copy();
        play(rightmost, 3, Row.MELEE);
        assertEquals(Rarity.LEGENDARY, rightmost.def(1).rarity());
        play(leftmost, 1, Row.MELEE);
        assertEquals(List.of(2, 3), List.of(leftmost.def(2).id(), leftmost.def(3).id()), "not the rightmost card");
    }

    @Test
    void oneiromancyPlaysAnyDeckCard() {
        // p0: 0 oneiromancy, 1, deck 2, 3 | p1: 4
        var state = Given.state().hand(0, card(ONEIROMANCY), unit(1, 1)).deck(0, unit(2, 3), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void allgodBoostsOneMoreDeckUnitPerOffering() {
        // p0: 0 allgod, 1 offering, deck 2..6 | p1: 7
        var state = Given.state().hand(0, card(ALLGOD), card(OFFERING))
                .deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1)).hand(1, unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        for (int unit : List.of(2, 3, 4, 5)) {
            choose(state, unit);
        }
        assertTrue(state.pendingChoice().isEmpty(), "3 targets + 1 Offering");
        assertEquals(List.of(3, 3, 3, 3, 1), List.of(state.power(2), state.power(3), state.power(4), state.power(5),
                state.power(6)));
    }
}
