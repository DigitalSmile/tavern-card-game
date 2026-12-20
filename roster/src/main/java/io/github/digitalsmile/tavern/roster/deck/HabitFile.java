package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.habit.CardTest;
import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.ai.habit.Lean;
import io.github.digitalsmile.tavern.ai.habit.Move;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/// A deck file's Habit (ADR 0103): its words, and the leans the search's prior follows.
///
/// ```json
/// {"text": "Cooldown engines on one row",
///  "leans": [{"move": "play", "keyword": ["cooldown"], "weight": 0.3},
///            {"move": "play", "color": "gold", "rounds": [1, 2], "weight": -0.3}]}
/// ```
///
/// A lean's card test takes `keyword` and `category` lists (one of each list is enough), `color`
/// (`bronze`, `gold`) and `type` (`unit`, `special`, `artifact`). A plain string is a Habit in words
/// only.
public final class HabitFile {

    private static final Set<String> LEAN_KEYS = Set.of("move", "keyword", "category", "color", "type", "rounds",
            "weight");

    private HabitFile() {
    }

    /// The Habit in `json`.
    ///
    /// @throws JsonException when it is not a Habit
    public static Habit read(JsonValue json) {
        if (json instanceof JsonString(String text)) {
            return new Habit(text, List.of());
        }
        var habit = json.asObject();
        try {
            var leans = habit.has("leans") ? habit.array("leans").map(lean -> lean(lean.asObject())) : List.<Lean>of();
            return new Habit(habit.string("text"), leans);
        } catch (IllegalArgumentException e) {
            throw new JsonException("not a Habit: " + e.getMessage(), e);
        }
    }

    private static Lean lean(JsonObject lean) {
        for (var key : lean.members().keySet()) {
            if (!LEAN_KEYS.contains(key)) {
                throw new JsonException("a lean has no " + key);
            }
        }
        var test = new CardTest(words(lean, "keyword"), words(lean, "category"),
                lean.find("color").map(color -> CardColor.valueOf(upper(color))),
                lean.find("type").map(type -> CardType.valueOf(upper(type))));
        var rounds = lean.has("rounds") ? new HashSet<>(lean.array("rounds").map(round -> Integer.parseInt(round.asText())))
                : Set.<Integer>of();
        for (int round : rounds) {
            if (round < 1 || round > 3) {
                throw new JsonException("no Round " + round);
            }
        }
        return new Lean(Move.parse(lean.string("move")), test, rounds, Double.parseDouble(lean.get("weight").asText()));
    }

    private static Set<String> words(JsonObject lean, String key) {
        return lean.has(key) ? Set.copyOf(lean.array(key).map(JsonValue::asText)) : Set.of();
    }

    private static String upper(JsonValue word) {
        return word.asText().toUpperCase(Locale.ROOT);
    }
}
