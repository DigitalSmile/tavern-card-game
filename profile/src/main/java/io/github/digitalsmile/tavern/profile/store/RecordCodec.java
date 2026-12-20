package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.Ladders;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Rating;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.record.Standing;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.DossierCodec;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/// The profile file's `record` (schema 2, ADR 0100):
///
/// ```json
/// "record": {
///   "ladders": {"modes": {"classic": {"score": 250, "matches": 2, "wins": 1}},
///               "classic": {"northern-realms": {"score": 250, "matches": 2, "wins": 1}},
///               "ratings": {"classic": 916}},
///   "dossiers": {"zyvik": {"matches": 2, "passPoint": {"1": {"count": 2, "sum": 13}}}},
///   "settings": {"language": "en", "cards": "artwork"},
///   "recent": ["zyvik", "velerad"],
///   "runs": [{"mode": "classic", "ended": "2026-10-10T18:00:00Z", "cups": […], "matches": […]}]
/// }
/// ```
///
/// The finished Runs (ADR 0173) are [FinishedRunCodec]'s, absent when there are none; the Dossiers are
/// [DossierCodec]'s; the settings are the game's names and values, which `:profile`
/// keeps without reading them.
final class RecordCodec {

    private RecordCodec() {
    }

    static JsonValue write(Record record) {
        var root = JsonObject.builder().put("ladders", ladders(record.ladders()));
        var dossiers = JsonObject.builder();
        new TreeMap<>(record.dossiers()).forEach((id, dossier) -> dossiers.put(id, DossierCodec.write(dossier)));
        root.put("dossiers", dossiers.build());
        if (!record.recent().isEmpty()) {
            root.put("recent", JsonArray.ofStrings(record.recent()));
        }
        if (!record.runs().isEmpty()) {
            root.put("runs", new JsonArray(record.runs().stream().map(FinishedRunCodec::write).toList()));
        }
        record.settings().ifPresent(settings -> {
            var object = JsonObject.builder();
            new TreeMap<>(settings).forEach(object::put);
            root.put("settings", object.build());
        });
        return root.build();
    }

    static Record read(JsonObject root) {
        var dossiers = new HashMap<String, Dossier>();
        root.object("dossiers").members().forEach((id, dossier) -> dossiers.put(id, DossierCodec.read(dossier)));
        var settings = root.find("settings").map(JsonValue::asObject).map(object -> {
            var values = new LinkedHashMap<String, String>();
            object.members().forEach((name, value) -> values.put(name, value.asText()));
            return (Map<String, String>) values;
        });
        var recent = root.has("recent") ? root.array("recent").map(JsonValue::asText) : List.<String>of();
        var runs = root.has("runs") ? root.array("runs").map(FinishedRunCodec::read) : List.<FinishedRun>of();
        return new Record(ladders(root.object("ladders")), dossiers, settings, recent, runs);
    }

    private static JsonValue ladders(Ladders ladders) {
        var modes = JsonObject.builder();
        new TreeMap<>(ladders.modes()).forEach((mode, standing) -> modes.put(mode.word(), standing(standing)));
        var classic = JsonObject.builder();
        new TreeMap<>(ladders.classic()).forEach((faction, standing) ->
                classic.put(Words.of(faction), standing(standing)));
        var ratings = JsonObject.builder();
        new TreeMap<>(ladders.ratings()).forEach((mode, rating) -> ratings.put(mode.word(), rating.elo()));
        return JsonObject.builder().put("modes", modes.build()).put("classic", classic.build())
                .put("ratings", ratings.build()).build();
    }

    private static Ladders ladders(JsonObject root) {
        var modes = new EnumMap<Mode, Standing>(Mode.class);
        root.object("modes").members().forEach((mode, standing) -> modes.put(mode(mode), standing(standing)));
        var classic = new EnumMap<Faction, Standing>(Faction.class);
        root.object("classic").members().forEach((faction, standing) ->
                classic.put(Words.parse(Faction.class, faction), standing(standing)));
        var ratings = new EnumMap<Mode, Rating>(Mode.class);
        root.object("ratings").members().forEach((mode, elo) -> ratings.put(mode(mode), new Rating(elo.asInt())));
        return new Ladders(modes, classic, ratings);
    }

    private static JsonValue standing(Standing standing) {
        return JsonObject.builder().put("score", standing.score()).put("matches", standing.matches())
                .put("wins", standing.wins()).build();
    }

    private static Standing standing(JsonValue json) {
        var object = json.asObject();
        return new Standing(object.longInteger("score"), object.integer("matches"), object.integer("wins"));
    }

    private static Mode mode(String word) {
        try {
            return Mode.parse(word);
        } catch (IllegalArgumentException e) {
            throw new JsonException(e.getMessage(), e);
        }
    }
}
