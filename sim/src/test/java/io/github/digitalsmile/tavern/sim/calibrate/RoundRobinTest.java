package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.agent.LookaheadAgent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.sim.calibrate.progress.BrokenGame;
import io.github.digitalsmile.tavern.sim.calibrate.progress.Progress;
import io.github.digitalsmile.tavern.sim.calibrate.schedule.GameScheduler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundRobinTest {

    private final Engine engine = new Engine();

    private List<Contestant> entrants() {
        return List.of(new Contestant("random", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed)),
                new Contestant("lookahead", "d1", TestCards.standardDeck1(), LookaheadAgent::new),
                new Contestant("random-2", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed)));
    }

    @Test
    void everyPairPlaysItsGamesAndTheBetterAgentRatesHigher() {
        var played = new AtomicInteger();
        var tally = new RoundRobin(engine, entrants()).run(6, 1, _ -> played.incrementAndGet());
        assertEquals(18, played.get());
        assertEquals(0, tally.failures());
        assertEquals(6, tally.games()[0][1]);
        assertEquals(12, tally.games(1));
        assertEquals(6, tally.points()[0][1] + tally.points()[1][0], 1e-9);
        var elo = EloFit.fit(tally);
        assertTrue(elo[1] > elo[0] && elo[1] > elo[2], "tier 1 above random");
        assertTrue(tally.cards().get(0).containsKey(0), "the deck's games are counted");
    }

    @Test
    void aRoundRobinIsAFunctionOfItsArguments() {
        var a = new RoundRobin(engine, entrants()).run(4, 7, _ -> {
        });
        var b = new RoundRobin(engine, entrants()).run(4, 7, _ -> {
        });
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(a.points()[i], b.points()[i]);
        }
        assertThrows(IllegalArgumentException.class, () -> new RoundRobin(engine, entrants().subList(0, 1)));
    }

    @Test
    void theThreadsAndTheCostsDoNotChangeTheTally() {
        var one = new RoundRobin(engine, entrants(), Progress.NONE, new GameScheduler(1)).run(4, 11, _ -> {
        });
        var dear = List.of(new Contestant("random", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed), 1),
                new Contestant("lookahead", "d1", TestCards.standardDeck1(), LookaheadAgent::new, 50),
                new Contestant("random-2", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed), 7));
        var many = new RoundRobin(engine, dear, Progress.NONE, new GameScheduler(5)).run(4, 11, _ -> {
        });
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(one.points()[i], many.points()[i]);
            assertArrayEquals(one.games()[i], many.games()[i]);
            assertEquals(one.cards().get(i).keySet(), many.cards().get(i).keySet());
        }
        assertThrows(IllegalArgumentException.class, () -> new Contestant("free", "d0", TestCards.standardDeck0(),
                (match, seed) -> new RandomAgent(seed), 0));
    }

    @Test
    void aPairsGamesAreTheSameWhicheverPairsArePlayed() {
        var full = new RoundRobin(engine, entrants()).run(4, 3, _ -> {
        });
        var some = new RoundRobin(engine, entrants()).run(4, 3, _ -> {
        }, (i, j) -> i == 1 || j == 1);
        assertEquals(0, some.games()[0][2], "the pair left out is empty");
        assertArrayEquals(full.points()[1], some.points()[1]);
        var merged = some.merge(full, (i, j) -> i == 0 && j == 2);
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(full.points()[i], merged.points()[i]);
        }
    }

    @Test
    void aBrokenGameIsLeftOutAndToldWithItsSeatsSeedAndCause() {
        var broken = Collections.synchronizedList(new ArrayList<BrokenGame>());
        var progress = new Progress() {
            @Override
            public void started(int total) {
            }

            @Override
            public void played() {
            }

            @Override
            public void broken(BrokenGame game) {
                broken.add(game);
            }
        };
        var entrants = List.of(
                new Contestant("random", "d0", TestCards.standardDeck0(), (match, seed) -> new RandomAgent(seed)),
                new Contestant("faulty", "d1", TestCards.standardDeck1(), (match, seed) -> (state, legal) -> {
                    throw new IllegalStateException("a faulty agent");
                }));

        var tally = new RoundRobin(engine, entrants, progress).run(4, 5, _ -> {
        });

        assertEquals(4, tally.failures());
        assertEquals(0, tally.games()[0][1], "no broken game is counted");
        assertEquals(4, broken.size());
        var game = broken.getFirst();
        assertTrue(List.of("random", "faulty").contains(game.first()), game.line());
        assertTrue(game.cause().startsWith("java.lang.IllegalStateException: a faulty agent at RoundRobinTest."),
                game.cause());
        assertTrue(game.line().contains(" vs ") && game.line().contains(", seed " + game.seed() + ": "), game.line());
    }
}
