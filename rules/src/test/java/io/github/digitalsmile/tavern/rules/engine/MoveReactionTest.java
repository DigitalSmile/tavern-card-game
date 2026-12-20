package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The `UNIT_MOVED` reaction: a unit moving to another row (within its side, or to the other side
/// through Seize) is seen by the board, for the side it lands on, and by the moved unit itself.
class MoveReactionTest {

    private static final CardDef WATCHER = unit(941, 1);
    private static final CardDef MOVER = unit(942, 1);
    private static final CardDef WALKER = unit(943, 2);
    private static final CardDef SEIZER = unit(944, 1);

    /// Boosts self by 1 for every move on its own side.
    private static final ReactionAbility COUNT_OWN_SIDE = (ctx, side, _, _) -> {
        if (side == ctx.side()) {
            ctx.boost(ctx.self(), 1);
        }
    };

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            WATCHER.id(), CardScript.builder().whenever(Reaction.UNIT_MOVED, COUNT_OWN_SIDE).build(),
            // Deploy: move every allied ranged unit to the melee row.
            MOVER.id(), CardScript.builder().deploy(ctx -> Board.row(ctx.state(), ctx.side(), Row.RANGED)
                    .forEach(id -> ctx.move(id, Row.MELEE))).build(),
            // Whenever moved, boost self by 10.
            WALKER.id(), CardScript.builder().whenever(Reaction.UNIT_MOVED, (ctx, _, unit, _) -> {
                if (unit == ctx.self()) {
                    ctx.boost(ctx.self(), 10);
                }
            }).build(),
            // Deploy: Seize the first enemy melee unit.
            SEIZER.id(), CardScript.builder().deploy(ctx -> Board.row(ctx.state(), ctx.enemy(), Row.MELEE).stream()
                    .findFirst().ifPresent(ctx::seize)).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(WATCHER, MOVER, WALKER, SEIZER));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CATALOG);

    @Test
    void aMoveIsSeenOnItsSideAndByTheMovedUnit() {
        // p0: 0 watcher melee, 1 walker ranged, 2 mover, 3 | p1: 4 watcher melee, 5
        var state = Given.state().melee(0, WATCHER).ranged(0, WALKER).hand(0, MOVER, unit(3, 1))
                .melee(1, WATCHER).hand(1, unit(5, 1)).build();
        harness.apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(2, state.power(0), "one move on its side");
        assertEquals(1, state.power(4), "none on the other side");
        assertEquals(12, state.power(1), "the walker sees its own move");
    }

    @Test
    void aSeizeCountsForTheSideTheUnitLandsOn() {
        // p0: 0 watcher melee, 1 seizer, 2 | p1: 3 walker melee, 4 watcher ranged, 5
        var state = Given.state().melee(0, WATCHER).hand(0, SEIZER, unit(2, 1))
                .melee(1, WALKER).ranged(1, WATCHER).hand(1, unit(5, 1)).build();
        harness.apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(0, state.sideOf(3));
        assertEquals(2, state.power(0), "the unit arrived on this side");
        assertEquals(1, state.power(4), "it left the other side");
        assertEquals(12, state.power(3), "a Seize is a move");
    }

    @Test
    void aLockedWatcherMissesTheMove() {
        // p0: 0 watcher melee, 1 walker ranged, 2 mover, 3 | p1: 4
        var state = Given.state().melee(0, WATCHER).ranged(0, WALKER).hand(0, MOVER, unit(3, 1)).hand(1, unit(4, 1))
                .build();
        state.addStatus(0, Status.LOCK);
        harness.apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(1, state.power(0));
    }
}
