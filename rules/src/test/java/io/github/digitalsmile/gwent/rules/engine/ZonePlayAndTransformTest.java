package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Artifacts on rows, plays from the hand and graveyards, cooldown reduction, creating into the
/// hand or deck, Transform and the turn's order-used flag (M2 batch 6). Ids: player 0's cards in
/// the order added, then player 1's.
class ZonePlayAndTransformTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private void choose(GameState state, int option) {
        apply(state, new Choose(List.of(option)));
    }

    @Test
    void aScriptedArtifactIsPlayedOntoARowAndDoesNotScore() {
        // p0: 0 trinket, 1 cheerleader (melee), 2 | p1: 3, 4
        var state = Given.state().hand(0, TestScripts.TRINKET).melee(0, TestScripts.CHEERLEADER).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        assertTrue(engine.legalActions(state).contains(new PlayCard(0, Row.RANGED, 0)));
        apply(state, new PlayCard(0, Row.RANGED, 0));
        choose(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(5, state.power(1), "Deploy boost 2; no 'whenever you play a unit' for an artifact");
        assertEquals(5, state.score(0));
        // the turn ended by itself: the artifact's Order has no Zeal
        apply(state, new PlayCard(3, Row.MELEE, 0));
        apply(state, new UseOrder(0));
        choose(state, 1);
        assertEquals(6, state.power(1));
    }

    @Test
    void anUnscriptedArtifactIsNotPlayable() {
        var state = Given.state().hand(0, TestCards.artifact(599), unit(1, 1)).hand(1, unit(2, 1)).build();
        assertTrue(engine.legalActions(state).stream()
                .noneMatch(action -> action instanceof PlayCard(int id, Row _, int _) && id == 0));
    }

    @Test
    void aUnitIsPlayedFromTheHandByAnAbility() {
        // p0: 0 recaller, 1 striker | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, TestScripts.RECALLER, TestScripts.STRIKER).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
        choose(state, 2);
        assertEquals(2, state.power(2), "the Striker's Deploy ran");
        assertEquals(1, state.activePlayer());
    }

    @Test
    void aUnitIsPlayedFromTheOpponentsGraveyardForThePlayer() {
        // p0: 0 necromancer, 1 | p1: 2 (4) graveyard, 3
        var state = Given.state().hand(0, TestScripts.NECROMANCER, unit(1, 1)).graveyard(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(0, state.sideOf(2));
        assertEquals(1, state.owner(2));
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void cooldownsCanBeReduced() {
        // p0: 0 wrench, 1 driller (melee, cooldown 2), 2 | p1: 3
        var state = Given.state().hand(0, TestScripts.WRENCH, unit(2, 1)).melee(0, TestScripts.DRILLER)
                .hand(1, unit(3, 1)).build();
        state.setCharges(2, -1);
        state.setCooldown(2, 3);
        apply(state, new PlaySpecial(0));
        var events = engine.apply(state, new Choose(List.of(2)));
        assertEquals(1, state.cooldown(2));
        assertTrue(events.contains(new CooldownChanged(2, 3, 1)));
    }

    @Test
    void cardsAreCreatedIntoTheHandAndTheDeck() {
        // p0: 0 scribe, 1, deck 2 | p1: 3
        var state = Given.state().hand(0, TestScripts.SCRIBE, unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        int before = state.instanceCount();
        apply(state, new PlaySpecial(0));
        assertEquals(before + 2, state.instanceCount());
        assertEquals(TestScripts.THUNDER.id(), state.def(state.cardAt(0, Zone.HAND, 1)).id());
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertFalse(state.fromStartingDeck(before));
    }

    @Test
    void aCardCreatedIntoAFullHandIsLost() {
        var given = Given.state().hand(0, TestScripts.SCRIBE).hand(1, unit(3, 1));
        for (int i = 0; i < 10; i++) {
            given.hand(0, unit(10 + i, 1));
        }
        var state = given.build();
        apply(state, new PlaySpecial(0));
        assertEquals(state.rules().handLimit(), state.zoneSize(0, Zone.HAND));
        assertTrue(Arrays.stream(state.cards(0, Zone.HAND)).noneMatch(id -> state.def(id).id() == TestScripts.THUNDER.id()));
        assertEquals(1, state.zoneSize(0, Zone.DECK), "the deck copy is still created");
    }

    @Test
    void transformMakesABaseCopyOfAnotherCard() {
        // p0: 0 alchemist, 1 | p1: 2 (9) shielded, 3
        var state = Given.state().hand(0, TestScripts.ALCHEMIST, unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        apply(state, new PlaySpecial(0));
        var events = engine.apply(state, new Choose(List.of(2)));
        assertTrue(events.contains(new CardTransformed(2, 2, TestScripts.TOKEN.id())));
        assertEquals(TestScripts.TOKEN.id(), state.def(2).id());
        assertEquals(1, state.power(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertFalse(state.hasStatus(2, Status.SHIELD));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    @Test
    void theOrderUsedFlagLastsOneTurn() {
        // p0: 0 initiate, 1 initiate, 2 ballista (melee) | p1: 3, 4
        var state = Given.state().hand(0, TestScripts.INITIATE, TestScripts.INITIATE).melee(0, TestScripts.BALLISTA)
                .hand(1, unit(3, 1), unit(4, 1)).melee(1, unit(5, 9)).build();
        state.setCharges(2, 1);
        apply(state, new UseOrder(2));
        choose(state, 5);
        assertTrue(state.orderUsed());
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(2, state.power(0), "an Order was used this turn");
        apply(state, new PlayCard(3, Row.MELEE, 0));
        assertFalse(state.orderUsed());
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(5, state.power(1));
    }
}
