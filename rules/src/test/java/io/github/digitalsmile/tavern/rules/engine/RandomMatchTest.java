package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.RandomPlay;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Property tests over many random matches: invariants hold after every action, every listed
/// action is legal and applies on a copy without touching the original, random unlisted
/// actions are rejected without side effects, and every match terminates within three rounds.
class RandomMatchTest {

    private final Engine engine = new Engine();

    @Test
    void randomMatchesKeepTheInvariantsAndTerminate() {
        var probe = Pcg32.seeded(99);
        for (long seed = 0; seed < 200; seed++) {
            var played = RandomPlay.play(engine, seed, seed * 31 + 7, state -> {
                InvariantChecker.requireValid(state);
                if (state.isOver()) {
                    assertTrue(engine.legalActions(state).isEmpty());
                    return;
                }
                var legal = engine.legalActions(state);
                assertFalse(legal.isEmpty());
                long hash = state.hash();
                for (var action : legal) {
                    assertTrue(engine.isLegal(state, action), action::toString);
                }
                engine.apply(state.copy(), legal.get(probe.nextInt(legal.size())));
                assertEquals(hash, state.hash(), "applying to a copy changed the original");

                var random = new PlayCard(probe.nextInt(60) - 5, Row.values()[probe.nextInt(2)], probe.nextInt(12) - 1);
                if (!legal.contains(random)) {
                    assertThrows(IllegalActionException.class, () -> engine.apply(state, random));
                    assertEquals(hash, state.hash(), "rejected action changed the state");
                }
            });
            var state = played.state();
            assertEquals(Phase.MATCH_OVER, state.phase());
            assertTrue(state.result().isPresent());
            assertTrue(state.round() >= 2 && state.round() <= 3, "round " + state.round());
        }
    }
}
