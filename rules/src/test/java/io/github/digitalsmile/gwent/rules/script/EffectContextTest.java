package io.github.digitalsmile.gwent.rules.script;

import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The reads of [EffectContext] that draw from the match PRNG.
class EffectContextTest {

    private static final List<Integer> OPTIONS = List.of(10, 11, 12, 13, 14);

    @Test
    void randomPicksDistinctOptionsUpToTheCount() {
        var picks = context(state()).random(OPTIONS, 3);
        assertEquals(3, picks.size());
        assertEquals(3, new HashSet<>(picks).size(), "distinct");
        assertTrue(OPTIONS.containsAll(picks));
    }

    @Test
    void randomTakesEveryOptionWhenThereAreTooFew() {
        assertEquals(List.of(11, 12), context(state()).random(List.of(11, 12), 5).stream().sorted().toList());
        assertEquals(List.of(), context(state()).random(List.of(), 2));
        assertEquals(List.of(), context(state()).random(OPTIONS, 0));
    }

    @Test
    void randomIsReplayableAndAdvancesThePrng() {
        var state = state();
        long before = state.hash();
        var copy = state.copy();
        assertEquals(context(state).random(OPTIONS, 3), context(copy).random(OPTIONS, 3), "same state, same picks");
        assertNotEquals(before, state.hash(), "drawing changes the state");
    }

    private static GameState state() {
        return Given.state().hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
    }

    private static EffectContext context(GameState state) {
        return new EffectContext(state, 0, 0, Zone.HAND, new ArrayList<Effect>());
    }
}
