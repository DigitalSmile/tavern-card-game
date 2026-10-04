package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Banish;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeRowEffectTurns;
import io.github.digitalsmile.gwent.rules.effect.Effect.Destroy;
import io.github.digitalsmile.gwent.rules.effect.Effect.Discard;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReturnToHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.Summon;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardBanished;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 11 (Neutral base set, ADR 0021): moving a card back to the hand,
/// Discard, changing row-effect durations, the turn-ending, destroyed and banished reactions,
/// summoning for the other player and transforming a graveyard card. Ids: player 0's cards in the
/// order added, then player 1's.
class BaseSetMechanicsTest {

    /// In the graveyard: "At the end of your turn, boost every allied unit by 1".
    private static final CardDef MOURNER = unit(901, 1);
    /// On the board: "At the end of your turn, set self to 10".
    private static final CardDef RESETTER = unit(902, 3);
    /// On the board: "Whenever a unit is destroyed, boost self by 1; whenever one is Banished, by 2".
    private static final CardDef WATCHER = unit(903, 1);
    private static final CardDef OTHER = unit(904, 2);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            MOURNER.id(), CardScript.builder()
                    .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                        if (player == ctx.side()) {
                            ctx.allyUnits().forEach(id -> ctx.boost(id, 1));
                        }
                    }).build(),
            RESETTER.id(), CardScript.builder().turnEnd(ctx -> ctx.setPower(ctx.self(), 10)).build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_DESTROYED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 1))
                    .whenever(Reaction.UNIT_BANISHED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 2))
                    .build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(MOURNER, RESETTER, WATCHER, OTHER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// Resolves `effect` and everything it causes, reactions included.
    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, happened);
            resolver.reactions(state, happened, produced);
            events.addAll(happened);
            queue.addAll(0, produced);
        }
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void aCardReturnsToItsOwnersHandFromTheBoardGraveyardOrDeckReset() {
        // p0: 0 (3) melee, 1 graveyard, 2 deck | p1: 3
        var state = Given.state().melee(0, RESETTER).graveyard(0, OTHER).deck(0, OTHER).hand(1, OTHER).build();
        state.setPower(0, 7);
        state.addStatus(0, Status.SHIELD);
        resolve(state, new ReturnToHand(0, 0));
        assertEquals(List.of(Zone.HAND, 3, 0), List.of(state.zoneOf(0), state.power(0), state.statuses(0)));
        resolve(state, new ReturnToHand(0, 1));
        resolve(state, new ReturnToHand(0, 2));
        assertEquals(List.of(0, 1, 2), List.of(state.cardAt(0, Zone.HAND, 0), state.cardAt(0, Zone.HAND, 1),
                state.cardAt(0, Zone.HAND, 2)));
    }

    @Test
    void returningToAFullHandFizzles() {
        var state = Given.state().melee(0, OTHER).hand(0, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER)
                .build();
        resolve(state, new ReturnToHand(0, 0));
        assertEquals(Zone.MELEE, state.zoneOf(0));
    }

    @Test
    void aDiscardedCardGoesToTheGraveyardOrIsBanishedWhenDoomed() {
        // p0: 0, 1 (Doomed off the board) hand | p1: 2
        var state = Given.state().hand(0, OTHER, OTHER, OTHER).hand(1, OTHER).build();
        state.setDoomedOffBoard(1, true);
        resolve(state, new Discard(0, 0));
        resolve(state, new Discard(0, 1));
        assertEquals(List.of(Zone.GRAVEYARD, Zone.BANISHED), List.of(state.zoneOf(0), state.zoneOf(1)));
    }

    @Test
    void aDeckCardCanBeMovedToTheGraveyardButABoardCardCannot() {
        // p0: 0 deck, 1 melee, 2 hand | p1: 3 (ADR 0029)
        var state = Given.state().deck(0, OTHER).melee(0, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        var events = resolve(state, new Discard(0, 0));
        resolve(state, new Discard(0, 1));
        assertEquals(List.of(Zone.GRAVEYARD, Zone.MELEE), List.of(state.zoneOf(0), state.zoneOf(1)));
        assertTrue(events.contains(new CardMoved(0, 0, Zone.DECK, 0, Zone.GRAVEYARD, 0)), events.toString());
    }

    @Test
    void aRowEffectIsLengthenedOrShortenedAndEndsAtZero() {
        var state = Given.state().hand(0, OTHER).hand(1, OTHER).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        var longer = resolve(state, new ChangeRowEffectTurns(0, 1, Row.MELEE, 3));
        assertEquals(5, state.rowEffectTurns(1, Row.MELEE));
        assertTrue(longer.contains(new RowEffectChanged(1, Row.MELEE, RowEffect.FROST, 2, 5)));
        var ended = resolve(state, new ChangeRowEffectTurns(0, 1, Row.MELEE, -9));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE));
        assertTrue(ended.contains(new RowEffectEnded(1, Row.MELEE, RowEffect.FROST)));
        assertTrue(resolve(state, new ChangeRowEffectTurns(0, 1, Row.RANGED, 1)).isEmpty(), "no effect there");
    }

    @Test
    void turnEndedReactionsComeBeforeTheBoardsTurnEndEffects() {
        // p0: 0 mourner graveyard, 1 resetter (3) melee, 2, 3 | p1: 4, 5
        var state = Given.state().graveyard(0, MOURNER).melee(0, RESETTER).hand(0, OTHER, OTHER).hand(1, OTHER, OTHER)
                .build();
        apply(state, new PlayCard(2, Row.RANGED, 0));
        assertEquals(10, state.power(1), "boosted to 4 first, then set to 10");
        assertEquals(3, state.power(2), "the played unit was boosted, then nothing reset it");
        apply(state, new PlayCard(4, Row.MELEE, 0));
        assertEquals(3, state.power(2), "not on the opponent's turn");
    }

    @Test
    void destroyedAndBanishedUnitsAreReactedTo() {
        // p0: 0 watcher, 1, 2 melee, 3 | p1: 4 (Doomed) melee, 5
        var state = Given.state().melee(0, WATCHER, OTHER, OTHER).hand(0, OTHER).melee(1, OTHER).hand(1, OTHER).build();
        state.addStatus(4, Status.DOOMED);
        resolve(state, new Destroy(9, 1));
        assertEquals(2, state.power(0));
        var banished = resolve(state, new Banish(9, 2));
        assertTrue(banished.contains(new CardBanished(2, 0, Zone.MELEE)));
        assertEquals(4, state.power(0));
        resolve(state, new Destroy(9, 4));
        assertEquals(5, state.power(0), "a Doomed unit destroyed counts as destroyed only");
        assertEquals(Zone.BANISHED, state.zoneOf(4));
    }

    @Test
    void aSummonForTheOtherPlayerPutsTheirDeckCardOnTheirSide() {
        // p0: 0 | p1: deck 1, 2
        var state = Given.state().hand(0, OTHER).deck(1, OTHER).hand(1, OTHER).build();
        resolve(state, new Summon(0, 1, 1, Row.MELEE));
        assertEquals(List.of(1, Zone.MELEE), List.of(state.sideOf(1), state.zoneOf(1)));
    }

    @Test
    void aGraveyardCardTransformsButABanishedOneDoesNot() {
        var state = Given.state().graveyard(0, OTHER).graveyard(0, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        state.moveCard(1, 0, Zone.BANISHED);
        resolve(state, new Transform(9, 0, RESETTER.id()));
        resolve(state, new Transform(9, 1, RESETTER.id()));
        assertEquals(RESETTER.id(), state.def(0).id());
        assertFalse(state.def(1).id() == RESETTER.id());
    }
}
