package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsThronebreakerCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/// Tests of [NorthernRealmsThronebreakerCards] (the Thronebreaker set, ADR 0032). Ids: player 0's cards in the order
/// added, then player 1's.
@Tag("data")
class NorthernRealmsThronebreakerCardsTest {

    @Test
    void reynardOdoBoostsTheUnitsItsOwnerPlays() {
        // p0: 0 reynard melee, 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(REYNARD_ODO)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertEquals(List.of(2, 1), List.of(state.power(1), state.power(3)));
    }

    @Test
    void reynardOdoBoostsTheBoostedAlliesOnceGraceful() {
        // p0: 0 reynard melee, 1 (3, boosted to 4), 2 (3) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(REYNARD_ODO)).ranged(0, unit(1, 3), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(1, 4);
        assertFalse(canUseOrder(state, 0), "Grace 12");
        state.setPower(0, 12);
        state.setMarks(0, 1); // Grace 12 reached (graceOrder registers it as the first Grace)
        order(state, 0);
        assertEquals(List.of(13, 5, 3), List.of(state.power(0), state.power(1), state.power(2)));
    }

    @Test
    void blackRaylaHitsHarderWhenInspired() {
        var state = Given.state().melee(0, card(BLACK_RAYLA)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        state.setPower(0, 7);
        order(state, 0);
        choose(state, 2);
        assertEquals(7, state.power(2));
    }
}
