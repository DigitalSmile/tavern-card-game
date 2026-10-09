package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInRow;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `MoveInRow` (ADR 0112): a board card changes its position on its row ("move self to the rightmost
/// position on this row", Dryad Matron), stopping at the ends; it is no row move. Ids: player 0's
/// cards in the order added, then player 1's.
class MoveInRowTest {

    /// "At the end of your turn, move self to the rightmost position on this row".
    private static final CardDef WALKER = unit(941, 2);
    /// "Whenever a unit moves, boost self by 1".
    private static final CardDef WATCHER = unit(942, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            WALKER.id(), CardScript.builder()
                    .turnEnd(ctx -> ctx.moveInRow(ctx.self(), ctx.state().rules().rowLimit())).build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_MOVED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 1)).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(WALKER, WATCHER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        resolver.resolve(state, effect, 0, new ArrayList<>(), events);
        InvariantChecker.requireValid(state);
        return events;
    }

    private static List<Integer> melee(GameState state, int side) {
        return Arrays.stream(state.cards(side, Zone.MELEE)).boxed().toList();
    }

    @Test
    void moveInRowStopsAtTheEndsOfTheRow() {
        // p0: 0, 1, 2 melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1), unit(1, 1), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        var events = resolve(state, new MoveInRow(9, 0, 1));
        assertEquals(List.of(1, 0, 2), melee(state, 0));
        assertEquals(List.of(new CardMoved(0, 0, Zone.MELEE, 0, Zone.MELEE, 1)), events);
        resolve(state, new MoveInRow(9, 0, 5));
        assertEquals(List.of(1, 2, 0), melee(state, 0), "up to the right end");
        resolve(state, new MoveInRow(9, 0, -5));
        assertEquals(List.of(0, 1, 2), melee(state, 0), "back to the left end");
        assertTrue(resolve(state, new MoveInRow(9, 3, 1)).isEmpty(), "a hand card does not move");
    }

    @Test
    void aMoveInTheRowIsNoRowMove() {
        // p0: 0 walker, 1 watcher melee, 2 | p1: 3
        var state = Given.state().melee(0, WALKER, WATCHER).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(List.of(1, 2, 0), melee(state, 0), "the walker moved at the end of the turn");
        assertEquals(WATCHER.power(), state.power(1), "no UNIT_MOVED");
    }
}
