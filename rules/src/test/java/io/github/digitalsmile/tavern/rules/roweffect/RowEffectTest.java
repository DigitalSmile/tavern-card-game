package io.github.digitalsmile.tavern.rules.roweffect;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectTick;
import io.github.digitalsmile.tavern.rules.effect.Effect.SpawnRowEffect;
import io.github.digitalsmile.tavern.rules.effect.EffectResolver;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// What each row effect does when it ticks, resolved directly (the engine queues the ticks at the
/// start of the row owner's turn; see `StartTriggersTest`).
class RowEffectTest {

    private final EffectResolver resolver = new EffectResolver(TestScripts.SCRIPTS, TestScripts.CATALOG);
    private final List<Event> events = new ArrayList<>();

    /// Resolves `effect` and everything it causes, depth-first like the engine.
    private void resolve(GameState state, Effect effect) {
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, events);
            queue.addAll(0, produced);
        }
    }

    /// p1's melee: 0 (5), 1 (3), 2 (7) with `effect` for `turns`.
    private GameState rowWith(RowEffect effect, int turns) {
        var state = Given.state().melee(1, unit(1, 5), unit(2, 3), unit(3, 7)).build();
        resolve(state, new SpawnRowEffect(-1, 1, Row.MELEE, effect, turns));
        return state;
    }

    private List<Integer> powers(GameState state) {
        return List.of(state.power(0), state.power(1), state.power(2));
    }

    @Test
    void spawningPutsTheEffectOnTheRowAndReplacesTheOldOne() {
        var state = rowWith(RowEffect.FROST, 3);
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.MELEE));
        assertEquals(3, state.rowEffectTurns(1, Row.MELEE));
        resolve(state, new SpawnRowEffect(-1, 1, Row.MELEE, RowEffect.FOG, 2));
        assertEquals(Optional.of(RowEffect.FOG), state.rowEffect(1, Row.MELEE));
        assertTrue(events.contains(new RowEffectEnded(1, Row.MELEE, RowEffect.FROST)));
        assertTrue(events.contains(new RowEffectSpawned(1, Row.MELEE, RowEffect.FOG, 2)));
        assertEquals(Optional.empty(), state.rowEffect(0, Row.MELEE));
    }

    @Test
    void frostHitsTheHighestUnitAndFogTheLowest() {
        var frost = rowWith(RowEffect.FROST, 3);
        resolve(frost, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(List.of(5, 3, 5), powers(frost));
        assertEquals(2, frost.rowEffectTurns(1, Row.MELEE));
        assertTrue(events.contains(new RowEffectTriggered(1, Row.MELEE, RowEffect.FROST, 2)));
        var fog = rowWith(RowEffect.FOG, 3);
        resolve(fog, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(List.of(5, 1, 7), powers(fog));
    }

    @Test
    void rainHitsTwoDifferentUnitsAndStormHitsAll() {
        var rain = rowWith(RowEffect.RAIN, 3);
        resolve(rain, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(15 - 2, rain.score(1));
        assertEquals(2, powers(rain).stream().filter(p -> p == 4 || p == 2 || p == 6).count());
        var storm = rowWith(RowEffect.STORM, 2);
        resolve(storm, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(List.of(4, 2, 6), powers(storm));
    }

    @Test
    void cataclysmSplitsThreeDamage() {
        var state = rowWith(RowEffect.CATACLYSM, 1);
        resolve(state, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(15 - 3, state.score(1));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE), "one turn only");
    }

    @Test
    void dragonsDreamStrikesOnlyWhenItRunsOut() {
        var state = rowWith(RowEffect.DRAGONS_DREAM, 2);
        resolve(state, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(List.of(5, 3, 7), powers(state));
        resolve(state, new RowEffectTick(-1, 1, Row.MELEE));
        assertEquals(5 - 3 + 4, state.score(1), "3 damage each; the 3-power unit is destroyed");
        assertTrue(events.contains(new RowEffectEnded(1, Row.MELEE, RowEffect.DRAGONS_DREAM)));
    }

    @Test
    void expectedDamageEstimatesTheThreat() {
        assertEquals(6, RowEffect.FROST.expectedDamage(1, 3));
        assertEquals(0, RowEffect.FROST.expectedDamage(0, 3));
        assertEquals(3, RowEffect.RAIN.expectedDamage(1, 3));
        assertEquals(8, RowEffect.STORM.expectedDamage(4, 2));
        assertEquals(6, RowEffect.CATACLYSM.expectedDamage(2, 2));
        assertEquals(12, RowEffect.DRAGONS_DREAM.expectedDamage(4, 3));
        assertEquals(0, RowEffect.FOG.expectedDamage(3, 0));
    }
}
