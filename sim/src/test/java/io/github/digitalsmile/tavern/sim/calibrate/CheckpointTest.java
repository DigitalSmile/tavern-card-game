package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.agent.LookaheadAgent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CheckpointTest {

    @TempDir
    Path dir;

    private Tally tally() {
        var engine = new Engine();
        var entrants = List.of(
                new Contestant("random", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed)),
                new Contestant("lookahead", "d1", TestCards.standardDeck1(), LookaheadAgent::new),
                new Contestant("random-2", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed)));
        return new RoundRobin(engine, entrants).run(3, 5, _ -> {
        });
    }

    @Test
    void aCheckpointReadsBackWhatWasWritten() throws IOException {
        var tally = tally();
        var file = dir.resolve("tune.json.checkpoint");
        var budgets = List.of(Ladder.rung(0), Ladder.rung(7), Ladder.RUNGS.getLast().budget());
        new Checkpoint(4, 3, 5, new int[]{0, 7, Ladder.RUNGS.size() - 1}, budgets, tally).write(file);
        var read = Checkpoint.read(file);
        // then: everything the tuner needs
        assertEquals(4, read.round());
        assertEquals(3, read.matches());
        assertEquals(5, read.seed());
        assertArrayEquals(new int[]{0, 7, Ladder.RUNGS.size() - 1}, read.levels());
        assertEquals(budgets, read.budgets());
        assertEquals(tally.names(), read.tally().names());
        assertEquals(tally.failures(), read.tally().failures());
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(tally.games()[i], read.tally().games()[i]);
            assertArrayEquals(tally.points()[i], read.tally().points()[i]);
        }
    }

    @Test
    void aRungAndABudgetForEveryEntrant() {
        assertThrows(IllegalArgumentException.class,
                () -> new Checkpoint(1, 3, 5, new int[]{0, 1}, List.of(Ladder.rung(0), Ladder.rung(1)), tally()));
    }
}
