package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.sim.demo.DeckSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class ConsoleMatchTest {

    private record Run(ConsoleSession session, String output) {
    }

    private static Run run(String input, long seed) {
        return run(input, seed, DeckSet.VANILLA);
    }

    private static Run run(String input, long seed, DeckSet decks) {
        var bytes = new ByteArrayOutputStream();
        var out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        var console = new ConsoleMatch(new BufferedReader(new StringReader(input)), out, decks);
        var session = console.play(seed, seed + 1);
        return new Run(session, bytes.toString(StandardCharsets.UTF_8));
    }

    /// A human who mulligans once, then each turn plays the first hand card to melee, and
    /// passes when a play is not possible; mistakes are mixed in.
    private static String script() {
        var input = new StringBuilder("help\nmull 1\nmull 42\nboard\ndone\nplay 1 middle\nfrobnicate\n");
        for (int i = 0; i < 60; i++) {
            input.append("done\nplay 1 melee\n");
            if (i % 3 == 2) {
                input.append("pass\n");
            }
        }
        return input.toString();
    }

    @Test
    void scriptedSessionPlaysAFullMatchThatReplaysToTheSameHash() {
        // when
        var run = run(script(), 11);
        // then
        assertTrue(run.session().result().isPresent(), run.output());
        assertTrue(run.output().contains("*** Match over: "), run.output());
        assertTrue(run.output().contains("Commands (numbers are the ones shown on the board)"));
        assertTrue(run.output().contains("No hand card '42'"));
        assertTrue(run.output().contains("Row must be 'melee' or 'ranged'"));
        assertTrue(run.output().contains("Unknown command 'frobnicate'"));
        assertTrue(run.output().contains("Final state hash: "));
        // and the replay, through its text form, reproduces the final state
        var replay = ReplayFormat.parse(ReplayFormat.write(run.session().replay()));
        var result = new ReplayRunner(DeckSet.VANILLA.engine(), DeckSet.VANILLA.catalog())
                .run(replay, true);
        assertEquals(run.session().finalHash(), result.hash());
    }

    /// With the scripted decks: answer choices, play units and specials, use orders, end turns.
    private static String scriptedInput() {
        var input = new StringBuilder("done\n");
        for (int i = 0; i < 200; i++) {
            input.append("done\nchoose 1\nplay 1 melee\nplay 1\nchoose 1\norder melee 1\nchoose 1\nend\n");
            if (i % 4 == 3) {
                input.append("pass\n");
            }
        }
        return input.toString();
    }

    @Test
    void scriptedDecksPlayAFullMatchWithChoicesAndOrdersThatReplays() {
        var run = run(scriptedInput(), 7, DeckSet.SCRIPTED);
        assertTrue(run.session().result().isPresent(), run.output());
        assertTrue(run.output().contains("scripted decks"));
        assertTrue(run.output().contains("Choose a target with 'choose <n>'"), run.output());
        assertTrue(run.output().contains(" targets "), run.output());
        var replay = ReplayFormat.parse(ReplayFormat.write(run.session().replay()));
        var result = new ReplayRunner(DeckSet.SCRIPTED.engine(), DeckSet.SCRIPTED.catalog())
                .run(replay, true);
        assertEquals(run.session().finalHash(), result.hash());
    }

    @Test
    void illegalActionsAreExplainedNotFatal() {
        var run = run("pass\nplay 1 melee\nquit\n", 3);
        assertTrue(run.output().contains("Not allowed: only allowed in phase PLAYING"), run.output());
        assertTrue(run.session().result().isEmpty());
    }

    @Test
    void quitLeavesTheMatch() {
        var run = run("quit\n", 5);
        assertTrue(run.output().contains("You leave the match."));
        assertTrue(run.session().result().isEmpty());
    }

    @Test
    void endOfInputLeavesTheMatch() {
        var run = run("done\n", 5);
        assertTrue(run.output().contains("Input closed"), run.output());
        assertTrue(run.session().result().isEmpty());
    }

    @Test
    void sameSeedsAndInputGiveTheSameSession() {
        var a = run(script(), 21);
        var b = run(script(), 21);
        assertEquals(a.output(), b.output());
        assertEquals(a.session().finalHash(), b.session().finalHash());
    }
}
