package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardMasterMirrorCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 21 (the Master Mirror set, ADR 0033). Ids: player 0's cards in the order
/// added, then player 1's.
@Tag("data")
class NilfgaardMasterMirrorCardsTest {

    @Test
    void urcheonBecomesDunyWhoGrowsWithTheSpyingEnemies() {
        // p0: 0 urcheon melee, 1 | p1: 2 (Spying), 3 melee, 4
        var state = Given.state().melee(0, card(URCHEON_OF_ERLENWALD)).hand(0, unit(1, 1)).melee(1, unit(2, 3), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.SPYING);
        order(state, 0);
        assertEquals(DUNY, state.def(0).id());
        assertEquals(6 + 1, state.power(0));
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void urcheonTransformsOnlyFromTheMeleeRow() {
        // p0: 0 urcheon ranged, 1 | p1: 2
        var state = Given.state().ranged(0, card(URCHEON_OF_ERLENWALD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void urcheonBoostsARandomAllyAtTheEndOfTheTurn() {
        // p0: 0 urcheon, 1 (3) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(URCHEON_OF_ERLENWALD), unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(3 + 1 + 1, state.power(1) + state.power(2));
        assertEquals(5, state.power(0));
    }

    @Test
    void dunyPlayedGrowsWithTheSpyingEnemies() {
        // p0: 0 duny, 1 | p1: 2, 3 (Spying) melee, 4
        var state = Given.state().hand(0, card(DUNY), unit(1, 1)).melee(1, unit(2, 3), unit(3, 3)).hand(1, unit(4, 1))
                .build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(3, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(6 + 2, state.power(0));
    }
}
