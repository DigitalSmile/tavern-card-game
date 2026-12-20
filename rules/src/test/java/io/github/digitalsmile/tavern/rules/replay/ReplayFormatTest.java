package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplayFormatTest {

    private static final List<Action> ALL_ACTIONS = List.of(
            new Mulligan(7), new EndMulligan(), new PlayCard(12, Row.MELEE, 0), new PlayCard(3, Row.RANGED, 4),
            new PlaySpecial(9), new Pass(), new EndTurn(), new UseOrder(5), new UseLeader(), new Choose(List.of()),
            new Choose(List.of(1, 2, 3)));

    private static Replay sample() {
        return new Replay(-42L,
                new DeckList(100, 101, List.of(1, 1, 2)),
                new DeckList(200, 101, List.of()),
                ALL_ACTIONS);
    }

    @Test
    void writesTheDocumentedLayout() {
        var text = ReplayFormat.write(new Replay(42, new DeckList(100, 101, List.of(1, 2)),
                new DeckList(200, 201, List.of(3)), List.of(new PlayCard(12, Row.MELEE, 0), new Pass())));
        assertEquals("""
                tavern-replay 2
                seed 42
                rules rounds-to-win 2 max-rounds 3 row-limit 9 hand-limit 10 initial-draw 10 round-draw 3 \
                first-mulligans 3 second-mulligans 2 later-mulligans 2 extra-mulligans 1 tie-gives-both true \
                min-deck-size 25 min-units 13 base-provisions 150 bronze-copies 2 gold-copies 1 stratagems 1 \
                variants none
                deck 0 leader 100 stratagem 101 cards 1 2
                deck 1 leader 200 stratagem 201 cards 3
                action play 12 melee 0
                action pass
                end
                """, text);
    }

    @Test
    void roundTripsEveryAction() {
        var replay = sample();
        assertEquals(replay, ReplayFormat.parse(ReplayFormat.write(replay)));
        for (var action : ALL_ACTIONS) {
            assertEquals(action, ReplayFormat.decode(ReplayFormat.encode(action)));
        }
    }

    @Test
    void ignoresCommentsAndBlankLines() {
        var text = "# recorded by a test\n\n" + ReplayFormat.write(sample()).replace("action pass\n", "action pass\n\n# x\n");
        assertEquals(sample(), ReplayFormat.parse(text));
    }

    @Test
    void theRulesAndAConcessionRoundTrip() {
        var rules = RuleSet.STANDARD.with(RuleVariant.values());
        var replay = new Replay(rules, 7, new DeckList(100, 101, List.of(1)), new DeckList(200, 201, List.of(2)),
                List.of(new EndMulligan()), OptionalInt.of(1));
        var text = ReplayFormat.write(replay);
        assertTrue(text.contains("\nconcede 1\nend\n"), text);
        assertEquals(replay, ReplayFormat.parse(text));
        assertEquals(RuleSet.STANDARD, ReplayFormat.parse(ReplayFormat.write(sample())).rules());
    }

    @Test
    void aVersionOneReplayReadsAsTheStandardRules() {
        var text = """
                tavern-replay 1
                seed 42
                deck 0 leader 100 stratagem 101 cards 1 2
                deck 1 leader 200 stratagem 201 cards 3
                action pass
                end
                """;
        var replay = ReplayFormat.parse(text);
        assertEquals(RuleSet.STANDARD, replay.rules());
        assertEquals(List.of(new Pass()), replay.actions());
        assertTrue(replay.conceded().isEmpty());
        assertThrows(ReplayFormatException.class, () -> ReplayFormat.parse(text.replace("end\n", "concede 0\nend\n")),
                "version 1 has no concessions");
    }

    @Test
    void reportsTheLineOfAnError() {
        var lines = ReplayFormat.write(sample()).split("\n");
        lines[5] = "action dance 3";
        var error = assertThrows(ReplayFormatException.class, () -> ReplayFormat.parse(String.join("\n", lines)));
        assertEquals(6, error.line());
        assertTrue(error.getMessage().contains("dance"));
    }

    @Test
    void rejectsMalformedInput() {
        var valid = ReplayFormat.write(sample());
        List<String> broken = List.of(
                valid.replace("tavern-replay 2", "other-replay 2"),
                valid.replace("tavern-replay 2", "tavern-replay 3"),
                valid.replace("max-rounds 3", "max-rounds x"),
                valid.replace("max-rounds 3", "max-turns 3"),
                valid.replace("max-rounds 3", "max-rounds 1"),
                valid.replace("tie-gives-both true", "tie-gives-both maybe"),
                valid.replace("variants none", "variants nonsense"),
                valid.replace("end\n", "concede 2\nend\n"),
                valid.replace("end\n", "concede 0\naction pass\nend\n"),
                valid.replace("tavern-replay 2", "tavern-replay 1"),
                valid.replace("seed -42", "seed x"),
                valid.replace("deck 1 ", "deck 0 "),
                valid.replace("stratagem 101 cards 1 1 2", "cards 1 1 2"),
                valid.replace("action play 12 melee 0", "action play 12 middle 0"),
                valid.replace("action pass", "action pass now"),
                valid.replace("end\n", ""),
                valid + "action pass\n");
        for (var text : broken) {
            assertThrows(ReplayFormatException.class, () -> ReplayFormat.parse(text), text);
        }
    }
}
