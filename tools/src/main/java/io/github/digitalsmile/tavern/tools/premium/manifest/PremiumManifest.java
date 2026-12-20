package io.github.digitalsmile.tavern.tools.premium.manifest;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.tools.premium.align.Alignment;
import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;

/// `manifest.json` of the baked premium streams: one entry per card, merged across runs (cards
/// outside a run keep their entry), in card id order. The game reads stream names, posters and the
/// alignment from it. Schema 2 added each stream's `poster` (ADR 0037).
public final class PremiumManifest {

    public static final int SCHEMA = 2;

    private final TreeMap<Integer, JsonObject> cards = new TreeMap<>();

    /// The manifest at `file`, or an empty one.
    public static PremiumManifest load(Path file) throws IOException {
        var manifest = new PremiumManifest();
        if (Files.isRegularFile(file)) {
            JsonReader.read(file).asObject().object("cards").members()
                    .forEach((id, card) -> manifest.cards.put(Integer.valueOf(id), card.asObject()));
        }
        return manifest;
    }

    /// Adds or replaces the cards' entries.
    public void putAll(Collection<BakedCard> baked) {
        for (var card : baked) {
            cards.put(card.cardId(), json(card));
        }
    }

    /// Whether the card has an entry without an error.
    public boolean baked(int cardId) {
        var card = cards.get(cardId);
        return card != null && !card.has("error");
    }

    public int size() {
        return cards.size();
    }

    /// The alignment the card's entry records, if any (a later run reuses it instead of aligning again).
    public Optional<Alignment> alignment(int cardId) {
        var card = cards.get(cardId);
        if (card == null || !(card.find("alignment").orElse(JsonNull.INSTANCE) instanceof JsonObject a)) {
            return Optional.empty();
        }
        return Optional.of(new Alignment(a.integer("x"), a.integer("y"), a.integer("width"), a.integer("height"),
                ((JsonNumber) a.get("score")).doubleValue()));
    }

    public JsonObject json() {
        var byId = JsonObject.builder();
        cards.forEach((id, card) -> byId.put(id.toString(), card));
        return JsonObject.builder()
                .put("schema", SCHEMA)
                .put("profiles", profiles())
                .put("cards", byId.build())
                .build();
    }

    public void write(Path file) throws IOException {
        JsonWriter.writeFile(file, json());
    }

    static JsonObject json(BakedCard card) {
        var streams = JsonObject.builder();
        for (var stream : card.streams()) {
            streams.put(stream.profile().cliName(), JsonObject.builder()
                    .put("file", stream.file())
                    .put("bytes", stream.bytes())
                    .put("codec", stream.codec())
                    .put("width", stream.width())
                    .put("height", stream.height())
                    .put("durationMs", stream.duration().toMillis())
                    .put("audio", stream.audio())
                    .put("poster", stream.poster().<JsonValue>map(JsonValue::of).orElse(JsonNull.INSTANCE))
                    .build());
        }
        var json = JsonObject.builder()
                .put("artId", card.artId())
                .put("sourceDurationMs", millis(card.sourceDuration()))
                .put("streams", streams.build())
                .put("alignment", card.alignment().<JsonValue>map(PremiumManifest::alignment).orElse(JsonNull.INSTANCE));
        if (card.placeholderArt()) {
            json.put("placeholderArt", true);
        }
        card.error().ifPresent(error -> json.put("error", error));
        return json.build();
    }

    private static JsonObject alignment(Alignment a) {
        return JsonObject.builder()
                .put("x", a.x())
                .put("y", a.y())
                .put("width", a.width())
                .put("height", a.height())
                .put("score", new JsonNumber(String.format(Locale.ROOT, "%.3f", a.score())))
                .put("trusted", a.trusted())
                .build();
    }

    private static JsonValue millis(Optional<Duration> duration) {
        return duration.<JsonValue>map(d -> JsonValue.of(d.toMillis())).orElse(JsonNull.INSTANCE);
    }

    private static JsonArray profiles() {
        var list = new ArrayList<JsonValue>();
        for (var profile : StreamProfile.values()) {
            list.add(JsonObject.builder()
                    .put("name", profile.cliName())
                    .put("codec", profile.codec())
                    .put("width", profile.width())
                    .put("height", profile.height())
                    .put("audio", profile.audio())
                    .build());
        }
        return new JsonArray(list);
    }
}
