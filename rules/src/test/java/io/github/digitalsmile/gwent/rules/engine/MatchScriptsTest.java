package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

    private final Engine engine = new Engine(CardScripts.of(Map.of(
            listener.id(), CardScript.builder()
                    .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, (_, _, _, _) -> heard.incrementAndGet()).build(),
            graced.id(), CardScript.builder().grace(3, _ -> reached.incrementAndGet()).build())),
            CardCatalog.of(List.of(listener, graced)));

    @Test
    void aCardThatBecomesAListenerFromTheHandIsHeard() {
        // p0: 0, 1 hand | p1: 2, 3 hand
        var state = Given.state().hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertNotNull(state.definitionsMemo(), "kept: no card of the match hears from a hand");
        assertEquals(0, heard.get());

        state.setDef(1, listener);
        engine.apply(state, new PlayCard(2, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(1, heard.get(), "the transformed card heard the play from player 0's hand");
    }

    @Test
    void aBoardCardThatBecomesGracedReachesItsGrace() {
        // p0: 0 melee (power 5), 1 hand | p1: 2, 3 hand
        var state = Given.state().melee(0, unit(1, 5)).hand(0, unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        engine.apply(state, new PlayCard(1, Row.MELEE, 1));
        assertNotNull(state.definitionsMemo(), "kept: no card of the match has a Grace");

        state.setDef(0, graced);
        engine.apply(state, new PlayCard(2, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(1, reached.get(), "power 5 reached the Grace of 3 after the next play");
    }

    @Test
    void aCopyPlaysAsTheOriginalWithTheMemoShared() {
        // p0: 0 listener, 1 hand | p1: 2, 3 hand
        var state = Given.state().hand(0, listener, unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        engine.apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(1, heard.get(), "the listener heard its own player's play");
        var copy = state.copy();
        engine.apply(state, new PlayCard(2, Row.MELEE, 0));
        engine.apply(copy, new PlayCard(2, Row.MELEE, 0));
        assertEquals(3, heard.get(), "and the other player's in both");
    }
}
