package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The `UNIT_SPAWNED` reaction (ADR 0027): a Spawn effect is seen by the board and by the new card,
/// "Spawn and play" is not a Spawn.
class SpawnReactionTest {

    private static final CardDef WATCHER = unit(931, 1);
    private static final CardDef SPAWNER = unit(932, 1);
    private static final CardDef MINION = unit(933, 2);
    private static final CardDef CREATOR = unit(934, 1);

    /// Boosts self by 1 for every Spawn on its own side.
    private static final ReactionAbility COUNT_OWN_SIDE = (ctx, side, _, _) -> {
        if (side == ctx.side()) {
            ctx.boost(ctx.self(), 1);
        }
    };

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            WATCHER.id(), CardScript.builder().whenever(Reaction.UNIT_SPAWNED, COUNT_OWN_SIDE).build(),
            SPAWNER.id(), CardScript.builder().deploy(ctx -> {
                ctx.spawn(MINION.id(), ctx.side(), Row.MELEE);
                ctx.spawn(MINION.id(), ctx.enemy(), Row.MELEE);
            }).build(),
            MINION.id(), CardScript.builder().whenever(Reaction.UNIT_SPAWNED, (ctx, _, unit, _) -> {
                if (unit == ctx.self()) {
                    ctx.boost(ctx.self(), 10);
                }
            }).build(),
            CREATOR.id(), CardScript.builder().deploy(ctx -> ctx.createAndPlay(MINION.id())).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(WATCHER, SPAWNER, MINION, CREATOR));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void aSpawnIsSeenOnTheSideItLandsOnAndByTheNewCard() {
        // p0: 0 watcher ranged, 1 spawner, 2 | p1: 3 watcher ranged, 4
        var state = Given.state().ranged(0, WATCHER).hand(0, SPAWNER, unit(2, 1)).ranged(1, WATCHER).hand(1, unit(4, 1))
                .build();
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(2, state.power(0), "one Spawn on its side");
        assertEquals(2, state.power(3), "one Spawn on the other side");
        int own = state.cardAt(0, Zone.MELEE, 1);
        int theirs = state.cardAt(1, Zone.MELEE, 0);
        assertEquals(List.of(12, 12), List.of(state.power(own), state.power(theirs)), "each sees its own Spawn");
    }

    @Test
    void spawnAndPlayIsNoSpawn() {
        // p0: 0 watcher ranged, 1 creator, 2 | p1: 3
        var state = Given.state().ranged(0, WATCHER).hand(0, CREATOR, unit(2, 1)).hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 0));
        apply(state, new Choose(List.of(Row.MELEE.ordinal())));
        assertEquals(2, state.zoneSize(0, Zone.MELEE));
        assertEquals(1, state.power(0));
    }

    @Test
    void aLockedWatcherMissesTheSpawn() {
        // p0: 0 watcher ranged, 1 spawner, 2 | p1: 3
        var state = Given.state().ranged(0, WATCHER).hand(0, SPAWNER, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.addStatus(0, Status.LOCK);
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(1, state.power(0));
    }
}
