package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCrimsonCurseCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 14 (the Crimson Curse set, ADR 0024). Ids: player 0's cards in
/// the order added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsCrimsonCurseCardsTest {

    @Test
    void queenAdaliaPlaysAShieldedCopyOfABronzeFromTheHand() {
        // p0: 0 adalia, 1 commando, 2 swallow | p1: 3
        var state = Given.state().hand(0, card(QUEEN_ADALIA), card(BLUE_STRIPES_COMMANDO), card(SWALLOW))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state), "bronze non-Neutral units");
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(copy).id());
        assertTrue(state.hasStatus(copy, Status.SHIELD));
        assertEquals(Zone.HAND, state.zoneOf(1), "the original stays");
    }

    @Test
    void windhalmGrowsBehindItsShieldAndRegainsOneAtGraceTen() {
        // p0: 0 windhalm melee, 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(WINDHALM_OF_ATTRE)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.addStatus(0, Status.SHIELD);
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "below Grace 10");
        play(state, 1, Row.MELEE);
        assertEquals(6, state.power(0));
        state.removeStatus(0, Status.SHIELD);
        state.setPower(0, 10);
        play(state, 3, Row.MELEE);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }
}
