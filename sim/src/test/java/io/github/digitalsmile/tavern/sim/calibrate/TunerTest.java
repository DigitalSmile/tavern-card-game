package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class TunerTest {

    private final CardData data = CardData.standard();
    private final List<CharacterProfile> characters = Roster.standard().all();
    private final Tuner tuner = new Tuner(new Engine(ScriptRegistry.standard(), data.pool()), data.pool(), characters);

    /// A made-up round-robin: each Character beats every one after it in the roster 3 games of 4.
    private Tally tally(List<String> names) {
        int n = names.size();
        var games = new int[n][n];
        var points = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    games[i][j] = 4;
                    points[i][j] = i < j ? 3 : 1;
                }
            }
        }
        var cards = new ArrayList<Map<Integer, int[]>>();
        names.forEach(_ -> cards.add(new HashMap<>()));
        return new Tally(names, games, points, cards, 0);
    }

    @Test
    void aResumedRunKeepsTheGamesOfEveryBudgetThatDidNotChange() {
        var names = characters.stream().map(CharacterProfile::id).toList();
        int[] levels = tuner.start();
        var checkpoint = Tuner.checkpoint(3, 4, 1, new Tuner.Step(levels, Tuner.budgets(levels), new double[levels.length],
                0, tally(names)));
        var resumed = tuner.step(checkpoint);
        // then: the ratings refitted from the games, the first above the last
        assertTrue(resumed.elo()[0] > resumed.elo()[names.size() - 1]);
        // and a round at the same rungs plays no game again
        var again = tuner.round(levels, 4, 1, _ -> {
        }, resumed);
        for (int i = 0; i < names.size(); i++) {
            assertArrayEquals(resumed.tally().points()[i], again.tally().points()[i]);
        }
        assertEquals(resumed.outside(characters), again.outside(characters));
    }

    @Test
    void aStrongerDeckStartsItsCharacterLower() {
        int top = Ladder.START;
        int[] plain = tuner.start();
        int raymond = index("raymond-maarloeve");
        int velerad = index("velerad");
        // given: the strongest Tier at the starting top, whatever its deck
        assertEquals(top, plain[raymond]);
        assertEquals(top, plain[velerad]);
        // when: Raymond's deck is weak and Velerad's strong
        int[] levels = tuner.start(Map.of("nr-knights", 1300.0, "nr-orders", 1700.0));
        // then: Raymond alone starts at the top, Velerad lower by about the decks' difference
        assertEquals(top, levels[raymond]);
        assertTrue(Ladder.elo(top) - Ladder.elo(levels[velerad]) >= 300, "rung " + levels[velerad]);
        assertTrue(levels[index("stjepan")] < plain[index("stjepan")], "every other Character follows Raymond down");
    }

    private int index(String id) {
        return characters.stream().map(CharacterProfile::id).toList().indexOf(id);
    }

    @Test
    void aCharacterNearItsBandsEdgeMovesTowardsItsMiddle() {
        int[] levels = tuner.start();
        var elo = new double[levels.length];
        for (int i = 0; i < elo.length; i++) {
            elo[i] = Tuner.middle(characters.get(i).tier());
        }
        // given: zyvik (T2) in his band at 1290, 10 short of its top, as the final could find him 40 higher
        int zyvik = index("zyvik");
        levels[zyvik] = 9;
        elo[zyvik] = 1290;
        var step = new Tuner.Step(levels.clone(), Tuner.budgets(levels), elo, 0, tally(
                characters.stream().map(CharacterProfile::id).toList()));
        // then: he is in his band but off the aim, and the next round moves him down alone (ADR 0206)
        assertEquals(0, step.outside(characters));
        assertEquals(1, step.offAim(characters));
        int[] next = tuner.next(step);
        assertTrue(next[zyvik] < 9, "rung " + next[zyvik]);
        for (int i = 0; i < levels.length; i++) {
            if (i != zyvik) {
                assertEquals(levels[i], next[i], characters.get(i).id());
            }
        }
        assertTrue(tuner.table(step).startsWith("shift 0, failures 0, outside 0, near an edge 1\n"), tuner.table(step));
    }

    @Test
    void theTableTellsInEdgeAndOut() {
        assertEquals("in", Tuner.place(1200, StrengthTier.T2));
        assertEquals("edge", Tuner.place(1290, StrengthTier.T2));
        assertEquals("edge", Tuner.place(1100, StrengthTier.T2));
        assertEquals("OUT", Tuner.place(1301, StrengthTier.T2));
    }

    @Test
    void aCheckpointOfOtherCharactersIsRefused() {
        var names = List.of("a", "b");
        var checkpoint = new Checkpoint(1, 4, 1, new int[]{0, 0}, Tuner.budgets(new int[]{0, 0}), tally(names));
        assertThrows(IllegalArgumentException.class, () -> tuner.step(checkpoint));
    }

    @Test
    void aStepStaysWithinTheRungsTheRoundsHaveBracketed() {
        int otto = index("otto-bamber");
        int[] levels = tuner.start();
        var elo = new double[levels.length];
        for (int i = 0; i < elo.length; i++) {
            var tier = characters.get(i).tier();
            elo[i] = (tier.low() + tier.high()) / 2.0;
        }
        var brackets = tuner.brackets();
        // given: rung 5 left otto-bamber (T2) below its band
        levels[otto] = 5;
        elo[otto] = 950;
        brackets.record(levels, elo);
        // when: rung 8 leaves him above it, and the ladder's step alone would go back to rung 5
        levels[otto] = 8;
        elo[otto] = 1446;
        var step = new Tuner.Step(levels.clone(), Tuner.budgets(levels), elo.clone(), 0, tally(
                characters.stream().map(CharacterProfile::id).toList()));
        brackets.record(step.levels(), step.elo());
        assertTrue(tuner.next(step)[otto] <= 5, "without the brackets, the swing");
        int[] next = tuner.next(step, brackets);
        // then: a rung between, the others where they were
        assertEquals(6, next[otto]);
        for (int i = 0; i < levels.length; i++) {
            if (i != otto) {
                assertEquals(levels[i], next[i], characters.get(i).id());
            }
        }
    }
}
