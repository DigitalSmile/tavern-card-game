package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/// A finished Run in the Record's `runs` (ADR 0173):
///
/// ```json
/// {"mode": "classic", "ended": "2026-10-10T18:00:00Z",
///  "cups": [{"preset": "tavern-cup", "standings": ["player", "velerad", …], "place": 1, "bonus": 625}],
///  "matches": [{"faction": "nilfgaard", "points": 162, "won": true}]}
/// ```
///
/// A custom Cup has no `preset`.
final class FinishedRunCodec {

    private FinishedRunCodec() {
    }

    static JsonValue write(FinishedRun run) {
        var cups = run.cups().stream().map(FinishedRunCodec::cup).toList();
        var matches = run.matches().stream().map(match -> (JsonValue) JsonObject.builder()
                .put("faction", Words.of(match.faction())).put("points", match.points())
                .put("won", match.won()).build()).toList();
        return JsonObject.builder().put("mode", run.mode().word()).put("ended", run.ended().toString())
                .put("cups", new JsonArray(cups)).put("matches", new JsonArray(matches)).build();
    }

    static FinishedRun read(JsonValue json) {
        var root = json.asObject();
        try {
            var cups = root.array("cups").map(FinishedRunCodec::cup);
            var matches = root.array("matches").map(value -> {
                var match = value.asObject();
                if (!match.has("won")) {
                    throw new JsonException("a Match without 'won'");
                }
                return new RunMatch(Words.parse(Faction.class, match.string("faction")), match.integer("points"),
                        match.bool("won", false));
            });
            return new FinishedRun(Mode.parse(root.string("mode")), Instant.parse(root.string("ended")), cups,
                    matches);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new JsonException("a broken finished Run: " + e.getMessage(), e);
        }
    }

    private static JsonValue cup(RunCup cup) {
        var object = JsonObject.builder();
        cup.preset().ifPresent(preset -> object.put("preset", preset));
        return object.put("standings", JsonArray.ofStrings(cup.standings())).put("place", cup.place())
                .put("bonus", cup.bonus()).build();
    }

    private static RunCup cup(JsonValue json) {
        var cup = json.asObject();
        return new RunCup(cup.find("preset").map(JsonValue::asText), cup.array("standings").map(JsonValue::asText),
                cup.integer("place"), cup.integer("bonus"));
    }
}
