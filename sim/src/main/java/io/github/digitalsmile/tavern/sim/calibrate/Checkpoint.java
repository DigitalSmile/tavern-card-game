package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/// A tuning run's state after a round (ADR 0107), so a run that is stopped resumes where it was: the
/// round, the matches per pair and the seed, each Character's rung and the Budget it played at, and the
/// games. Points are kept as half points, whole numbers. The card counts are not kept: tuning does not
/// rate cards.
///
/// @param round   the rounds played
/// @param matches the games per pair
/// @param seed    the seed of the games
/// @param levels  each Character's rung
/// @param budgets the Budget each played at, the rung's when the round was played
/// @param tally   the games
public record Checkpoint(int round, int matches, long seed, int[] levels, List<Budget> budgets, Tally tally) {

    public Checkpoint {
        levels = levels.clone();
        budgets = List.copyOf(budgets);
        if (levels.length != tally.names().size() || budgets.size() != levels.length) {
            throw new IllegalArgumentException("a rung and a Budget for every entrant");
        }
    }

    /// Writes it to `file`, atomically, so a run stopped while writing keeps the last one.
    public void write(Path file) throws IOException {
        var names = tally.names();
        var games = new ArrayList<JsonValue>();
        var halves = new ArrayList<JsonValue>();
        for (int i = 0; i < names.size(); i++) {
            int row = i;
            games.add(JsonArray.ofLongs(IntStream.range(0, names.size()).mapToObj(j -> tally.games()[row][j]).toList()));
            halves.add(JsonArray.ofLongs(IntStream.range(0, names.size())
                    .mapToObj(j -> Math.round(2 * tally.points()[row][j])).toList()));
        }
        var json = JsonObject.builder().put("round", round).put("matches", matches).put("seed", seed)
                .put("names", JsonArray.ofStrings(names))
                .put("levels", JsonArray.ofLongs(IntStream.of(levels).boxed().toList()))
                .put("budgets", JsonArray.ofStrings(budgets.stream().map(BudgetSpec::format).toList()))
                .put("games", new JsonArray(games)).put("half-points", new JsonArray(halves))
                .put("failures", tally.failures()).build();
        JsonWriter.writeFile(file, json);
    }

    /// The checkpoint in `file`.
    ///
    /// @throws JsonException when it is broken
    public static Checkpoint read(Path file) throws IOException {
        var json = JsonReader.read(file).asObject();
        var names = json.array("names").map(JsonValue::asText);
        int n = names.size();
        var games = new int[n][n];
        var points = new double[n][n];
        for (int i = 0; i < n; i++) {
            var gameRow = json.array("games").get(i).asArray();
            var halfRow = json.array("half-points").get(i).asArray();
            for (int j = 0; j < n; j++) {
                games[i][j] = gameRow.get(j).asInt();
                points[i][j] = halfRow.get(j).asInt() / 2.0;
            }
        }
        var cards = new ArrayList<Map<Integer, int[]>>();
        for (int i = 0; i < n; i++) {
            cards.add(new HashMap<>());
        }
        var tally = new Tally(names, games, points, cards, json.integer("failures"));
        int[] levels = json.array("levels").map(JsonValue::asInt).stream().mapToInt(Integer::intValue).toArray();
        var budgets = json.array("budgets").map(value -> BudgetSpec.parse(value.asText()));
        return new Checkpoint(json.integer("round"), json.integer("matches"), json.longInteger("seed"), levels, budgets,
                tally);
    }
}
