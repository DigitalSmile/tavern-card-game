package io.github.digitalsmile.gwent.rules.replay;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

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
                gwent-replay 1
                seed 42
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
    void reportsTheLineOfAnError() {
        var lines = ReplayFormat.write(sample()).split("\n");
        lines[4] = "action dance 3";
        var error = assertThrows(ReplayFormatException.class, () -> ReplayFormat.parse(String.join("\n", lines)));
        assertEquals(5, error.line());
        assertTrue(error.getMessage().contains("dance"));
    }

    @Test
    void rejectsMalformedInput() {
        var valid = ReplayFormat.write(sample());
        List<String> broken = List.of(
                valid.replace("gwent-replay 1", "gwent-replay 2"),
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
