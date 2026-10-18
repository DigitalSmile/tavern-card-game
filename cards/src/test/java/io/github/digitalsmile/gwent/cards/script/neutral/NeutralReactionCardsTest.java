package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BALLISTA;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral reaction, deck-play and stratagem cards (M2 batch 3).
@Tag("data")
class NeutralReactionCardsTest {

    @Test
    void johnnyAndSarahReactToOwnSpecials() {
        // p0: 0 johnny, 1 sarah (board), 2 swallow, 3 | p1: 4 (5) board, 5
        var state = Given.state().melee(0, card(JOHNNY), card(SARAH)).hand(0, card(SWALLOW), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 2);
        choose(state, 4);
        assertEquals(9, state.power(4), "Swallow +6, Johnny -2 (the only enemy)");
        assertEquals(12, state.power(0) + state.power(1), "Sarah boosted one of the two by 2");
    }

    @Test
    void peasantMilitiaCountsOnlyUnitsWithDeploy() {
        // p0: 0 militia (board), 1 ballista (deploy), 2 vanilla, 3 | p1: 4 (5), 5, 6
        var state = Given.state().melee(0, card(PEASANT_MILITIA)).hand(0, card(BALLISTA), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 4);
        assertEquals(5, state.power(0));
        play(state, 5, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0), "no Deploy keyword");
    }

    @Test
    void doubleCrossAndMarchingOrdersPlayTheExtremeUnitsFromTheDeck() {
        // p0: 0 double-cross, 1 marching orders, 2 | deck 3 (2), 4 (9), 5 (1) | p1: 6, 7
        var state = Given.state().hand(0, card(ALZURS_DOUBLE_CROSS), card(MARCHING_ORDERS), unit(2, 1))
                .deck(0, unit(3, 2), unit(4, 9), unit(5, 1)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(4));
        play(state, 6, Row.MELEE);
        special(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(5));
    }

    @Test
    void royalDecreeLetsThePlayerPickAnyDeckUnit() {
        var state = Given.state().hand(0, card(ROYAL_DECREE), unit(1, 1)).deck(0, unit(2, 2), card(SWALLOW), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state), "units only");
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    @Test
    void stratagemsBoostShieldVeilOrHurt() {
        // p0: 0 advantage, 1 skull (melee), 2 (2) melee, 3 | p1: 4 dagger (melee), 5 (6) melee, 6
        var state = Given.state().melee(0, card(TACTICAL_ADVANTAGE), card(CRYSTAL_SKULL), unit(2, 2)).hand(0, unit(3, 1))
                .melee(1, card(CEREMONIAL_DAGGER), unit(5, 6)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        state.setCharges(4, 1);
        order(state, 0);
        choose(state, 2);
        order(state, 1);
        choose(state, 2);
        assertEquals(11, state.power(2));
        assertTrue(state.hasStatus(2, Status.VEIL));
        play(state, 3, Row.RANGED);
        order(state, 4);
        choose(state, 2);
        assertEquals(8, state.power(2));
        assertEquals(0, state.vitality(2), "Veil blocks the Bleeding");
    }
}
