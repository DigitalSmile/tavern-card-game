package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.roster.character.Roster;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalibrationMainTest {

    @Test
    void aTuneOutputGivesItsBudgetsToTheCharactersItNames() {
        var json = JsonReader.parse("""
                {"characters": {
                  "stjepan": {"elo": 900, "rung": 6, "budget": "i400,n1,p0.6,s0.84,b1"},
                  "velerad": {"elo": 1750}
                }}""");
        var budgets = CalibrationMain.tuned(json);
        // then: only the entries with a Budget
        assertEquals(Map.of("stjepan", BudgetSpec.parse("i400,n1,p0.6,s0.84,b1")), budgets);
        var characters = Roster.standard().all();
        var tuned = CalibrationMain.withTuned(characters, budgets);
        for (int i = 0; i < characters.size(); i++) {
            var expected = characters.get(i).id().equals("stjepan") ? budgets.get("stjepan") : characters.get(i).budget();
            assertEquals(expected, tuned.get(i).budget(), characters.get(i).id());
        }
    }

    @Test
    void thePairsAreEachScoreFromBothSidesWithoutTheUnplayed() {
        var names = List.of("a", "b", "c");
        var games = new int[3][3];
        var points = new double[3][3];
        games[0][1] = 4;
        games[1][0] = 4;
        points[0][1] = 3;
        points[1][0] = 1;
        var cards = new ArrayList<Map<Integer, int[]>>();
        names.forEach(_ -> cards.add(new HashMap<>()));
        var pairs = CalibrationMain.pairs(new Tally(names, games, points, cards, 0));
        assertEquals("0.750", pairs.object("a").get("b").asText());
        assertEquals("0.250", pairs.object("b").get("a").asText());
        assertEquals(0, pairs.object("c").members().size(), "c played nobody");
    }

    @Test
    void aCalibrationKeepsTheDecksRunsOwnGamesAndSeed() {
        var measured = JsonReader.parse("""
                {"characters": {"a": {"elo": 900}}, "pairs": {"a": {}}, "matches": 40, "seed": 2, "shift": 1340}""")
                .asObject();
        var decks = JsonReader.parse("""
                {"decks": {"d": 1500}, "cards": {"d": {}}, "pairs": {"d": {}}, "matches": 40, "seed": 1,
                 "inputs": {"cards": "c", "decks": "d", "code": "x", "budget": "b"}}""").asObject();
        var all = CalibrationMain.all(measured, decks, 40, 2);
        assertEquals(40, all.integer("matches"));
        assertEquals(2, all.integer("seed"));
        assertEquals(40, all.integer("deck-matches"));
        assertEquals(1, all.integer("deck-seed"), "the decks were played once, on the tuning's seed");
        assertEquals(1500, all.object("decks").integer("d"));
        assertEquals(1340, all.integer("shift"));
        assertEquals(List.of("characters", "decks", "cards", "pairs", "deck-pairs", "matches", "deck-matches", "seed",
                "deck-seed", "shift"), List.copyOf(all.members().keySet()));
    }

    @Test
    void moreGoesOnPastAFinishedTuningWhereResumeStopsAtItsRounds() {
        assertEquals(8, CalibrationMain.lastRound("resume", 8, 5));
        assertEquals(14, CalibrationMain.lastRound("more", 6, 8));
    }
}
