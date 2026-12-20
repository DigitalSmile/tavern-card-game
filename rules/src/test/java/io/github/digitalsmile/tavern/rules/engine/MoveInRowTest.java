package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInRow;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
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

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CATALOG);

    private static List<Integer> melee(GameState state, int side) {
        return Arrays.stream(state.cards(side, Zone.MELEE)).boxed().toList();
    }

    @Test
    void moveInRowStopsAtTheEndsOfTheRow() {
        // p0: 0, 1, 2 melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1), unit(1, 1), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        var events = harness.resolveAlone(state, new MoveInRow(9, 0, 1));
        assertEquals(List.of(1, 0, 2), melee(state, 0));
        assertEquals(List.of(new CardMoved(0, 0, Zone.MELEE, 0, Zone.MELEE, 1)), events);
        harness.resolveAlone(state, new MoveInRow(9, 0, 5));
        assertEquals(List.of(1, 2, 0), melee(state, 0), "up to the right end");
        harness.resolveAlone(state, new MoveInRow(9, 0, -5));
        assertEquals(List.of(0, 1, 2), melee(state, 0), "back to the left end");
        assertTrue(harness.resolveAlone(state, new MoveInRow(9, 3, 1)).isEmpty(), "a hand card does not move");
    }

    @Test
    void aMoveInTheRowIsNoRowMove() {
        // p0: 0 walker, 1 watcher melee, 2 | p1: 3
        var state = Given.state().melee(0, WALKER, WATCHER).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        harness.apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(List.of(1, 2, 0), melee(state, 0), "the walker moved at the end of the turn");
        assertEquals(WATCHER.power(), state.power(1), "no UNIT_MOVED");
    }
}
