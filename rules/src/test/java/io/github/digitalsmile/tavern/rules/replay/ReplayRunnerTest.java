package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.fixture.RandomPlay;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplayRunnerTest {

    /// Final state hash of `golden/m1-vanilla.replay`: it pins the rules, the PRNG and the state
    /// layout. Update it deliberately and say why in the commit.
    private static final String GOLDEN_HASH = "f1e460e3a4b99b27";

    private final Engine engine = new Engine();
    private final ReplayRunner runner = new ReplayRunner(engine, TestCards.standardCatalog());

    @Test
    void goldenReplayReachesTheRecordedHash() throws IOException {
        // given
        var replay = ReplayFormat.parse(resource("/golden/m1-vanilla.replay"));
        // when
        var result = runner.run(replay, true);
        // then
        assertTrue(result.finalState().isOver());
        assertEquals(GOLDEN_HASH, Fnv1a64.hex(result.hash()));
    }

    @Test
    void recordedMatchesReplayToTheSameHashThroughText() {
        for (long seed = 0; seed < 25; seed++) {
            // given
            var played = RandomPlay.play(engine, seed, seed + 1000, _ -> {
            });
            // when
            var parsed = ReplayFormat.parse(ReplayFormat.write(played.replay()));
            var result = runner.run(parsed, true);
            // then
            assertEquals(played.replay(), parsed);
            assertEquals(played.state().hash(), result.hash());
            assertEquals(played.state().result(), result.finalState().result());
        }
    }

    @Test
    void replayIsDeterministic() {
        var replay = RandomPlay.play(engine, 5, 6, _ -> {
        }).replay();
        assertEquals(runner.run(replay).hash(), runner.run(replay).hash());
        assertTrue(runner.run(replay).eventCount() > replay.actions().size());
    }

    @Test
    void tamperedReplayFailsLoudly() {
        var replay = RandomPlay.play(engine, 5, 6, _ -> {
        }).replay();
        var actions = new ArrayList<>(replay.actions());
        actions.add(new Pass());
        var tampered = new Replay(replay.seed(), replay.deck0(), replay.deck1(), actions);
        assertThrows(IllegalActionException.class, () -> runner.run(tampered));
    }

    @Test
    void outcomeOfAReplayIsReproduced() {
        var played = RandomPlay.play(engine, 77, 78, _ -> {
        });
        Outcome expected = played.state().result().orElseThrow();
        assertEquals(expected, runner.run(played.replay()).finalState().result().orElseThrow());
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = Objects.requireNonNull(ReplayRunnerTest.class.getResourceAsStream(name), name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
