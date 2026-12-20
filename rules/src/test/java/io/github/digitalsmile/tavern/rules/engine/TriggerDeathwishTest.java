package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `EffectContext.triggerDeathwish` (the Monsters starter deck, Abaya): a unit's Deathwish runs
/// while it stays on the board, for its own side and from its row. Ids: player 0's cards in the
/// order added, then player 1's.
class TriggerDeathwishTest {

    /// "Deathwish: Damage all units on the opposite row by 2."
    private static final CardDef MARTYR = unit(931, 3);
    /// "Deploy: Trigger the Deathwish ability of the unit to the left."
    private static final CardDef PRIEST = unit(932, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            MARTYR.id(), CardScript.builder()
                    .deathwish(ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 2))).build(),
            PRIEST.id(), CardScript.builder()
                    .deploy(ctx -> ctx.adjacent().stream().findFirst().ifPresent(ctx::triggerDeathwish)).build()));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CardCatalog.of(List.of(MARTYR, PRIEST)));

    @Test
    void theDeathwishRunsFromTheUnitsRowAndItStaysOnTheBoard() {
        // p0: 0 martyr ranged, 1 priest, 2 | p1: 3 (5) ranged, 4 (5) melee, 5
        var state = Given.state().ranged(0, MARTYR).hand(0, PRIEST, unit(2, 1))
                .ranged(1, unit(3, 5)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        harness.apply(state, new PlayCard(1, Row.RANGED, 1));
        assertEquals(3, state.power(3), "the opposite row of the martyr");
        assertEquals(5, state.power(4));
        assertEquals(Zone.RANGED, state.zoneOf(0), "not destroyed");
        assertTrue(state.zoneOf(1).isRow());
    }
}
