package io.github.digitalsmile.tavern.cards.dump;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/// Reads `data.json` as returned by the card database API with `language=all&response=json`.
///
/// Shape: `{"request": {"REQUEST": {"version": …}}, "response": {"0": {id, attributes, en, ru, …}, …}}`.
public final class DumpReader {

    private static final Set<String> NON_LOCALE_MEMBERS = Set.of("id", "attributes");

    private DumpReader() {
    }

    public static Dump read(Path file) throws IOException {
        return parse(JsonReader.read(file));
    }

    public static Dump parse(JsonValue document) {
        var root = document.asObject();
        var version = root.find("request")
                .map(JsonValue::asObject)
                .flatMap(r -> r.find("REQUEST"))
                .map(JsonValue::asObject)
                .map(r -> r.string("version", ""))
                .orElse("");
        var cards = new ArrayList<DumpCard>();
        for (var entry : root.object("response").members().entrySet()) {
            try {
                cards.add(card(entry.getValue().asObject()));
            } catch (JsonException e) {
                throw new JsonException("dump record '" + entry.getKey() + "': " + e.getMessage(), e);
            }
        }
        return new Dump(version, cards);
    }

    private static DumpCard card(JsonObject record) {
        var id = record.object("id");
        var texts = new LinkedHashMap<String, LocalizedText>();
        for (var member : record.members().entrySet()) {
            if (!NON_LOCALE_MEMBERS.contains(member.getKey()) && member.getValue() instanceof JsonObject text) {
                texts.put(member.getKey(), text(text));
            }
        }
        return new DumpCard(
                id.integer("card"),
                id.integer("art"),
                id.find("audio").map(JsonValue::asInt).orElse(0),
                attributes(record.object("attributes")),
                texts,
                record);
    }

    private static DumpAttributes attributes(JsonObject a) {
        return new DumpAttributes(
                a.string("set", ""),
                a.string("type", ""),
                a.string("color", ""),
                a.string("rarity", ""),
                a.string("faction", ""),
                a.string("factionSecondary", ""),
                a.find("power").map(JsonValue::asInt).orElse(0),
                a.find("armor").map(JsonValue::asInt).orElse(0),
                a.find("provision").map(JsonValue::asInt).orElse(0),
                a.find("reach").map(JsonValue::asInt).orElse(0),
                a.string("artist", ""),
                related(a.string("related", "")));
    }

    /// `related` is a comma-separated id list in a string, e.g. `"112404, 112403"`.
    static List<Integer> related(String text) {
        return Arrays.stream(text.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .map(Integer::valueOf)
                .toList();
    }

    private static LocalizedText text(JsonObject t) {
        return new LocalizedText(
                t.string("name", ""),
                t.string("category", ""),
                t.string("ability", ""),
                t.string("ability_html", ""),
                t.string("keyword_html", ""),
                t.string("flavor", ""));
    }
}
