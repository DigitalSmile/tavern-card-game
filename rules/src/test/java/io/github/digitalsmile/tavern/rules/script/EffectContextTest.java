package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The reads of [EffectContext] that draw from the match PRNG, and its read-only view of the state.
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

    @Test
    void tiePicksDrawFromThePrngOnlyWithRandomTies() {
        // given: units 0 and 1 tie at power 3, unit 2 is lower
        var standard = Given.state().melee(0, unit(1, 3), unit(2, 3), unit(3, 1)).hand(1, unit(4, 1)).build();
        long before = standard.hash();
        // then
        assertEquals(Optional.of(0), context(standard).highestOne(List.of(0, 1, 2)), "the first in board order");
        assertEquals(Optional.of(2), context(standard).lowestOne(List.of(0, 1, 2)));
        assertEquals(Optional.of(1), context(standard).pickTied(List.of(1, 0)));
        assertEquals(before, standard.hash(), "no draw without the variant");

        var random = Given.state().rules(RuleSet.STANDARD.with(RuleVariant.RANDOM_TIES)).seed(5)
                .melee(0, unit(1, 3), unit(2, 3)).hand(1, unit(4, 1)).build();
        var picks = new HashSet<Integer>();
        for (int i = 0; i < 40; i++) {
            picks.add(context(random).highestOne(List.of(0, 1)).orElseThrow());
        }
        assertEquals(Set.of(0, 1), picks, "a tie is drawn from the match PRNG");
    }

    @Test
    void theStateIsTheMatchSeenThroughItsView() {
        var state = state();
        GameView view = context(state).state();
        assertSame(state, view);
    }

    private static GameState state() {
        return Given.state().hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
    }

    private static EffectContext context(GameState state) {
        return new EffectContext(state, 0, 0, Zone.HAND, new ArrayList<Effect>());
    }
}
