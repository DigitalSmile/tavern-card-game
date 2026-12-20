package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResolverPartTest {

    private final ScriptTable table = ScriptTable.of(TestScripts.SCRIPTS);
    private final CardScript[] infusions = new CardScript[CardScripts.MAX_INFUSIONS];
    private final ReactionDispatcher dispatcher = new ReactionDispatcher(table, TestScripts.CATALOG, infusions,
            List.of());

    @Test
    void partsBuiltOverAnotherShareItsTables() {
        // given
        var lifecycle = new BoardLifecycle(dispatcher);
        var combat = new CombatOps(dispatcher, lifecycle);
        var parts = List.of(dispatcher, lifecycle, combat, new ZoneOps(lifecycle), new TurnCycle(dispatcher, combat));
        // then: one table, so the match's script memo is kept between the parts (it is keyed by the table)
        for (var part : parts) {
            assertSame(table, part.scripts);
            assertSame(TestScripts.CATALOG, part.catalog);
            assertSame(infusions, part.infusions);
        }
    }

    @Test
    void aDefinitionTheCatalogLacksComesFromTheMatch() {
        // given
        var state = Given.state().melee(0, unit(1, 5)).build();
        // then
        assertSame(state.def(0), dispatcher.definition(state, 1));
        assertSame(TestScripts.STRIKER, dispatcher.definition(state, TestScripts.STRIKER.id()));
    }

    @Test
    void theChecksOfACardsPlace() {
        // given
        var state = Given.state().melee(0, unit(1, 5)).hand(0, unit(2, 1)).graveyard(0, unit(3, 1)).build();
        int leader = state.leaderInstance(0);
        // then
        assertTrue(ResolverPart.onBoard(state, 0));
        assertFalse(ResolverPart.onBoard(state, 1));
        assertTrue(ResolverPart.inPlayOrHand(state, 1));
        assertFalse(ResolverPart.inPlayOrHand(state, 2));
        assertTrue(ResolverPart.isLeader(state, leader));
        assertFalse(ResolverPart.isLeader(state, 0));
        assertTrue(ResolverPart.hasOrderData(state, 0));
        assertTrue(ResolverPart.hasOrderData(state, leader));
        assertFalse(ResolverPart.hasOrderData(state, 1));
        assertEquals(0, ResolverPart.controller(state, 1), "off the board: the owner");
        assertEquals(-1, ResolverPart.controller(state, -1), "nobody");
    }
}
