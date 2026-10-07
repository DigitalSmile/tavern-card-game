package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.event.Event.CreateRequested;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `Create`: offers drawn with the match PRNG, answered by card id, then "create and play".
/// Ids: player 0's cards in the order added, then player 1's, then the command zone.
class CreateTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void catalogsOfferImplementedUnitsAndSpecials() {
        var creatable = TestScripts.CATALOG.creatable();
        assertTrue(creatable.contains(TestScripts.THUNDER));
        assertTrue(creatable.stream().allMatch(CardCatalog::canBeCreated));
        assertFalse(creatable.contains(TestScripts.COMMANDER), "leader abilities are never created");
        assertEquals(List.of(), CardCatalog.of(List.of(), List.of()).creatable());
    }

    @Test
    void createOffersThreeDistinctCardsAndPlaysThePick() {
        // p0: 0 conjurer, 1 | p1: 2
        var state = Given.state().hand(0, TestScripts.CONJURER, unit(1, 1)).hand(1, unit(2, 1)).build();
        var events = apply(state, new PlaySpecial(0));
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(ChoiceKind.CARD, choice.kind());
        assertEquals(3, new HashSet<>(choice.options()).size());
        assertTrue(choice.options().stream()
                .allMatch(id -> TestScripts.CATALOG.require(id).type() == CardType.UNIT));
        assertTrue(events.contains(new CreateRequested(0, 0, choice.options())));
        int picked = choice.options().get(1);
        events = apply(state, new Choose(List.of(picked)));
        int created = state.instanceCount() - 1;
        assertTrue(events.contains(new CardCreated(created, picked, 0, Zone.BANISHED)));
        assertTrue(state.pendingChoice().orElseThrow().placement());
        apply(state, new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Zone.RANGED, state.zoneOf(created));
        assertEquals(picked, state.def(created).id());
        assertFalse(state.fromStartingDeck(created));
        assertEquals(1, state.activePlayer(), "the special was the turn's card");
    }

    @Test
    void theOffersComeFromTheMatchPrng() {
        var a = Given.state().seed(5).hand(0, TestScripts.CONJURER, unit(1, 1)).hand(1, unit(2, 1)).build();
        var b = a.copy();
        apply(a, new PlaySpecial(0));
        apply(b, new PlaySpecial(0));
        assertEquals(a.pendingChoice().orElseThrow().options(), b.pendingChoice().orElseThrow().options());
        var other = Given.state().seed(6).hand(0, TestScripts.CONJURER, unit(1, 1)).hand(1, unit(2, 1)).build();
        apply(other, new PlaySpecial(0));
        assertFalse(a.hash() == other.hash());
    }

    @Test
    void aCreatedSpecialResolvesRightAway() {
        // p0: 0 stormcaller, 1 | p1: 2 (5) board, 3
        var state = Given.state().hand(0, TestScripts.STORMCALLER, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        apply(state, new PlaySpecial(0));
        assertEquals(List.of(TestScripts.THUNDER.id()), state.pendingChoice().orElseThrow().options());
        apply(state, new Choose(List.of(TestScripts.THUNDER.id())));
        int thunder = state.instanceCount() - 1;
        assertEquals(Zone.GRAVEYARD, state.zoneOf(thunder));
        assertEquals(ChoiceKind.TARGET, state.pendingChoice().orElseThrow().kind());
        apply(state, new Choose(List.of(2)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void aOnePowerCopyOfAStartingDeckUnit() {
        // p0: 0 copyist, 1 (7) deck | p1: 2
        var state = Given.state().hand(0, TestScripts.COPYIST).deck(0, unit(1, 7)).hand(1, unit(2, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(1), state.pendingChoice().orElseThrow().options(), "card id 1, the 7-power unit");
        apply(state, new Choose(List.of(1)));
        apply(state, new Choose(List.of(Row.MELEE.ordinal())));
        int copy = state.instanceCount() - 1;
        assertEquals(1, state.power(copy));
        assertEquals(Zone.MELEE, state.zoneOf(copy));
    }

    @Test
    void aCreatedUnitWithoutRoomStaysOutOfTheGame() {
        var given = Given.state().hand(0, TestScripts.COPYIST).deck(0, unit(1, 7)).hand(1, unit(2, 1));
        for (int i = 0; i < 8; i++) {
            given.melee(0, unit(10 + i, 1)).ranged(0, unit(20 + i, 1));
        }
        var state = given.melee(0, unit(30, 1)).build();
        int copyist = 0;
        apply(state, new PlayCard(copyist, Row.RANGED, 0));
        apply(state, new Choose(List.of(state.pendingChoice().orElseThrow().options().getFirst())));
        int copy = state.instanceCount() - 1;
        assertEquals(Zone.BANISHED, state.zoneOf(copy));
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void withoutCandidatesTheCreateFizzles() {
        var state = Given.state().hand(0, TestScripts.COPYIST).hand(1, unit(2, 1)).build();
        var events = apply(state, new PlayCard(0, Row.MELEE, 0));
        assertTrue(state.pendingChoice().isEmpty());
        assertTrue(events.stream().noneMatch(CreateRequested.class::isInstance));
    }
}
