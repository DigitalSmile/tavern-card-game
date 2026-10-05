package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveToHand;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 20 (the Thronebreaker set, ADR 0032): the cards each player played this
/// match and this round, and moving a deck card into a player's hand. Ids: player 0's cards in the
/// order added, then player 1's.
class PlayHistoryTest {

    /// Deploy: "Play the top card of your deck."
    private static final CardDef PULLER = unit(931, 1);
    /// A special that does nothing.
    private static final CardDef FIZZLE = special(932);
    private static final CardDef OTHER = unit(933, 2);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            PULLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.deck().stream().reduce((_, top) -> top).ifPresent(ctx::playFromDeck)).build(),
            FIZZLE.id(), CardScript.builder().deploy(_ -> {
            }).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(PULLER, FIZZLE, OTHER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> resolve(GameState state, Effect effect) {
        var produced = new ArrayList<Effect>();
        var events = new ArrayList<Event>();
        resolver.resolve(state, effect, 0, produced, events);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void everyPlayIsRecordedFromAnyZone() {
        // p0: 0 puller, 1 fizzle, 2, deck 3 | p1: 4, 5
        var state = Given.state().hand(0, PULLER, FIZZLE, OTHER).deck(0, OTHER).hand(1, OTHER, OTHER).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        apply(state, new Choose(List.of(Row.RANGED.ordinal())));
        assertArrayEquals(new int[]{PULLER.id(), OTHER.id()}, state.plays(0));
        apply(state, new PlayCard(4, Row.MELEE, 0));
        apply(state, new PlaySpecial(1));
        assertEquals(List.of(3, 1, 1, 1), List.of(state.playsThisRound(0), state.playsThisRound(1),
                state.timesPlayed(0, FIZZLE.id()), state.timesPlayed(0, OTHER.id())));
    }

    @Test
    void aPlayFromTheRightEndOfTheHandIsNoted() {
        // p0: 0, 1, 2 fizzle | p1: 3, 4
        var state = Given.state().hand(0, OTHER, OTHER, FIZZLE).hand(1, OTHER, OTHER).build();
        assertEquals(-1, state.rightmostPlay(0));
        apply(state, new PlaySpecial(2));
        assertEquals(2, state.rightmostPlay(0));
        apply(state, new PlayCard(3, Row.MELEE, 0));
        assertEquals(List.of(2, -1), List.of(state.rightmostPlay(0), state.rightmostPlay(1)), "3 was the left one of two");
        state.setActivePlayer(0);
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(-1, state.rightmostPlay(0));
    }

    @Test
    void theRoundCountStartsOverButTheMatchHistoryStays() {
        // p0: 0, 1 | p1: 2 (passed)
        var state = Given.state().hand(0, OTHER, OTHER).hand(1, OTHER).passed(1).build();
        state.recordPlay(0, OTHER.id());
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(List.of(0, 1), List.of(state.playsThisRound(0), state.timesPlayed(0, OTHER.id())));
    }

    @Test
    void aDeckCardMovesIntoAnotherPlayersHandAndBecomesTheirs() {
        // p0: 0 | p1: deck 1, 2
        var state = Given.state().hand(0, OTHER).deck(1, OTHER).hand(1, OTHER).build();
        var events = resolve(state, new MoveToHand(9, 1, 0));
        assertEquals(List.of(Zone.HAND, 0, 0), List.of(state.zoneOf(1), state.sideOf(1), state.owner(1)));
        assertTrue(events.contains(new CardMoved(1, 1, Zone.DECK, 0, Zone.HAND, 1)), events.toString());
        assertTrue(resolve(state, new MoveToHand(9, 1, 1)).isEmpty(), "only from a deck");
    }

    @Test
    void aFullHandTakesNoCard() {
        var full = Given.state().hand(0, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER)
                .deck(1, OTHER).hand(1, OTHER).build();
        resolve(full, new MoveToHand(9, 10, 0));
        assertEquals(Zone.DECK, full.zoneOf(10));
    }
}
