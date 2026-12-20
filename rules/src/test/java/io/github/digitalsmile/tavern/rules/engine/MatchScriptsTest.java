package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.MatchScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// What the engine keeps of a match's scripts (ADR 0176): the zone reactions and Graces of the match's
/// cards, worked out once, must follow a card that becomes another (a Transform) after they were kept.
/// Ids: player 0's cards in the order added, then player 1's.
class MatchScriptsTest {

    private final AtomicInteger heard = new AtomicInteger();
    private final AtomicInteger reached = new AtomicInteger();

    // Whenever a unit is played, from the hand.
    private final CardDef listener = unit(971, 1);
    // Grace 3.
    private final CardDef graced = unit(972, 1);

    private final CardScripts scripts = CardScripts.of(Map.of(
            listener.id(), CardScript.builder()
                    .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, (_, _, _, _) -> heard.incrementAndGet()).build(),
            graced.id(), CardScript.builder().grace(3, _ -> reached.incrementAndGet()).build()));

    private final EngineHarness harness = new EngineHarness(scripts, CardCatalog.of(List.of(listener, graced)));

    @Test
    void theMemoHoldsWhatTheMatchsCardsHearFromEachZoneAndWhetherOneHasAGrace() {
        // given: p0: 0 listener, 1 hand | p1: 2 graced melee
        var table = ScriptTable.of(scripts);
        var state = Given.state().hand(0, listener, unit(2, 1)).melee(1, graced).build();
        // when
        var memo = MatchScripts.of(table, state);
        // then
        assertEquals(ScriptTable.bit(Reaction.UNIT_PLAYED), memo.heardIn(Zone.HAND));
        assertEquals(0, memo.heardIn(Zone.DECK));
        assertEquals(0, memo.heardIn(Zone.MELEE), "nothing for a row");
        assertTrue(memo.graces());
        assertTrue(memo.isFor(table));
        assertFalse(memo.isFor(ScriptTable.of(scripts)), "another table, even of the same scripts");
        var plain = MatchScripts.of(table, Given.state().hand(0, unit(1, 1)).melee(1, unit(2, 1)).build());
        assertEquals(0, plain.heardIn(Zone.HAND));
        assertFalse(plain.graces());
    }

    @Test
    void aCardThatBecomesAListenerFromTheHandIsHeard() {
        // p0: 0, 1 hand | p1: 2, 3 hand
        var state = Given.state().hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        harness.engine().apply(state, new PlayCard(0, Row.MELEE, 0));
        assertNotNull(state.definitionsMemo(), "kept: no card of the match hears from a hand");
        assertEquals(0, heard.get());

        state.setDef(1, listener);
        harness.apply(state, new PlayCard(2, Row.MELEE, 0));
        assertEquals(1, heard.get(), "the transformed card heard the play from player 0's hand");
    }

    @Test
    void aBoardCardThatBecomesGracedReachesItsGrace() {
        // p0: 0 melee (power 5), 1 hand | p1: 2, 3 hand
        var state = Given.state().melee(0, unit(1, 5)).hand(0, unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        harness.engine().apply(state, new PlayCard(1, Row.MELEE, 1));
        assertNotNull(state.definitionsMemo(), "kept: no card of the match has a Grace");

        state.setDef(0, graced);
        harness.apply(state, new PlayCard(2, Row.MELEE, 0));
        assertEquals(1, reached.get(), "power 5 reached the Grace of 3 after the next play");
    }

    @Test
    void aCopyPlaysAsTheOriginalWithTheMemoShared() {
        // p0: 0 listener, 1 hand | p1: 2, 3 hand
        var state = Given.state().hand(0, listener, unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        harness.engine().apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(1, heard.get(), "the listener heard its own player's play");
        var copy = state.copy();
        harness.engine().apply(state, new PlayCard(2, Row.MELEE, 0));
        harness.engine().apply(copy, new PlayCard(2, Row.MELEE, 0));
        assertEquals(3, heard.get(), "and the other player's in both");
    }
}
