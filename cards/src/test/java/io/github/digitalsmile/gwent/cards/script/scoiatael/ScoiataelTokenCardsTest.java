package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_ARCHER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael tokens: a Spawned Elven Deadeye is Doomed and leaves the game when destroyed.
class ScoiataelTokenCardsTest {

    @Test
    void elvenDeadeyeIsDoomed() {
        // p0: 0 waylay, 1 | p1: 2 (5) melee, 3 archer, 4; 5 the Deadeye
        var state = Given.state().hand(0, card(WAYLAY), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, card(DOL_BLATHANNA_ARCHER), unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        int deadeye = state.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, state.def(deadeye).id());
        assertTrue(state.hasStatus(deadeye, Status.DOOMED));
        play(state, 3, Row.MELEE);
        choose(state, deadeye);
        assertEquals(Zone.BANISHED, state.zoneOf(deadeye), "destroyed: banished, not in the graveyard");
    }
}
