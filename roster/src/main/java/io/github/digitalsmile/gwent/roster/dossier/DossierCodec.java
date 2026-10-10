package io.github.digitalsmile.gwent.roster.dossier;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;

/// A [Dossier] as JSON, for the Record's file (ADR 0100):
///
/// ```json
/// {"matches": 3, "decklist": {"leader": 202148, "stratagem": 202140, "cards": [122301]},
///  "passPoint": {"1": {"count": 2, "sum": 13}}, "bleedRate": {"count": 1, "sum": 2}, "maxBurst": 17,
///  "rowPreference": {"melee": 5, "ranged": 3}, "engineList": {"122301": 2}, "mulliganPattern": {"122301": 1},
///  "decks": [{"leader": 202148, "stratagem": 202140, "cards": [122301], "matches": 3, "wins": 2}]}
/// ```
///
/// `decks` (ADR 0178) holds each deck by its key, the cards in id order.
///
/// Members a Character never recorded are left out.
public final class DossierCodec {

    private DossierCodec() {
    }

    public static JsonValue write(Dossier dossier) {
        var root = JsonObject.builder().put("matches", dossier.matches());
        dossier.decklist().ifPresent(deck -> root.put("decklist", JsonObject.builder()
                .put("leader", deck.leaderId()).put("stratagem", deck.stratagemId())
                .put("cards", JsonArray.ofLongs(deck.cardIds())).build()));
        if (!dossier.passPoint().isEmpty()) {
            var passes = JsonObject.builder();
            new TreeMap<>(dossier.passPoint()).forEach((round, tally) -> passes.put(String.valueOf(round), tally(tally)));
            root.put("passPoint", passes.build());
        }
        if (dossier.bleedRate().count() > 0) {
            root.put("bleedRate", tally(dossier.bleedRate()));
        }
        dossier.maxBurst().ifPresent(burst -> root.put("maxBurst", burst));
        if (!dossier.rowPreference().isEmpty()) {
            var rows = JsonObject.builder();
            new EnumMap<>(dossier.rowPreference()).forEach((row, count) -> rows.put(word(row), count));
            root.put("rowPreference", rows.build());
        }
        counts(root, "engineList", dossier.engineList());
        counts(root, "mulliganPattern", dossier.mulliganPattern());
        if (!dossier.decks().isEmpty()) {
            var decks = dossier.decks().entrySet().stream()
                    .sorted(Comparator.comparing((Map.Entry<DeckList, DeckRecord> entry) -> entry.getKey().leaderId())
                            .thenComparing(entry -> entry.getKey().stratagemId())
                            .thenComparing(entry -> entry.getKey().cardIds().toString()))
                    .map(entry -> (JsonValue) JsonObject.builder().put("leader", entry.getKey().leaderId())
                            .put("stratagem", entry.getKey().stratagemId())
                            .put("cards", JsonArray.ofLongs(entry.getKey().cardIds()))
                            .put("matches", entry.getValue().matches()).put("wins", entry.getValue().wins()).build())
                    .toList();
            root.put("decks", new JsonArray(decks));
        }
        return root.build();
    }

    /// The Dossier in `json`.
    ///
    /// @throws JsonException when it is not one
    public static Dossier read(JsonValue json) {
        var root = json.asObject();
        try {
            var deck = root.find("decklist").map(JsonValue::asObject).map(object -> new DeckList(object.integer("leader"),
                    object.integer("stratagem"), object.array("cards").map(JsonValue::asInt)));
            var passes = new HashMap<Integer, Tally>();
            root.find("passPoint").map(JsonValue::asObject).ifPresent(object -> object.members()
                    .forEach((round, tally) -> passes.put(Integer.parseInt(round), tally(tally.asObject()))));
            var rows = new EnumMap<Row, Integer>(Row.class);
            root.find("rowPreference").map(JsonValue::asObject).ifPresent(object -> object.members()
                    .forEach((row, count) -> rows.put(row(row), count.asInt())));
            return new Dossier(root.integer("matches"), deck, passes,
                    root.find("bleedRate").map(value -> tally(value.asObject())).orElse(Tally.EMPTY),
                    root.find("maxBurst").map(value -> OptionalInt.of(value.asInt())).orElse(OptionalInt.empty()),
                    rows, counts(root, "engineList"), counts(root, "mulliganPattern"), decks(root));
        } catch (IllegalArgumentException e) {
            throw new JsonException("not a Dossier: " + e.getMessage(), e);
        }
    }

    private static Map<DeckList, DeckRecord> decks(JsonObject root) {
        var decks = new HashMap<DeckList, DeckRecord>();
        root.find("decks").map(JsonValue::asArray).ifPresent(array -> array.values().forEach(value -> {
            var deck = value.asObject();
            var key = DeckRecord.key(deck.integer("leader"), deck.integer("stratagem"),
                    deck.array("cards").map(JsonValue::asInt));
            if (decks.put(key, new DeckRecord(deck.integer("matches"), deck.integer("wins"))) != null) {
                throw new IllegalArgumentException("a deck listed twice");
            }
        }));
        return decks;
    }

    private static JsonValue tally(Tally tally) {
        return JsonObject.builder().put("count", tally.count()).put("sum", tally.sum()).build();
    }

    private static Tally tally(JsonObject object) {
        return new Tally(object.integer("count"), object.longInteger("sum"));
    }

    private static void counts(JsonObject.Builder root, String key, Map<Integer, Integer> counts) {
        if (!counts.isEmpty()) {
            var object = JsonObject.builder();
            new TreeMap<>(counts).forEach((card, count) -> object.put(String.valueOf(card), count));
            root.put(key, object.build());
        }
    }

    private static Map<Integer, Integer> counts(JsonObject root, String key) {
        var counts = new HashMap<Integer, Integer>();
        root.find(key).map(JsonValue::asObject).ifPresent(object -> object.members()
                .forEach((card, count) -> counts.put(Integer.parseInt(card), count.asInt())));
        return counts;
    }

    private static String word(Row row) {
        return row.name().toLowerCase(Locale.ROOT);
    }

    private static Row row(String word) {
        return Row.valueOf(word.toUpperCase(Locale.ROOT));
    }
}
