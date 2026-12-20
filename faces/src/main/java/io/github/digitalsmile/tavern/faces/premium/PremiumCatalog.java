package io.github.digitalsmile.tavern.faces.premium;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/// The game's view of a premium bake (ADR 0072): `manifest.json` of `tavern-tools premium`
/// (ADR 0016; schema 2, with the posters of ADR 0037), read into the cards whose bake has no error.
/// The tool writes the manifest; this is the one reader of its format outside the tool.
public final class PremiumCatalog {

    /// The manifest's file name in the bake's directory.
    public static final String MANIFEST = "manifest.json";
    /// The schema this reads.
    public static final int SCHEMA = 2;
    /// The board stream's profile name.
    public static final String BOARD = "board";
    /// The inspect stream's profile name.
    public static final String INSPECT = "inspect";

    /// No bake: no card is premium.
    public static final PremiumCatalog EMPTY = new PremiumCatalog(Map.of());

    private final Map<Integer, PremiumCard> cards;

    private PremiumCatalog(Map<Integer, PremiumCard> cards) {
        this.cards = Map.copyOf(cards);
    }

    /// The bake's cards in `manifest`, a parsed `manifest.json`.
    ///
    /// @throws IllegalArgumentException for another schema
    public static PremiumCatalog of(JsonObject manifest) {
        int schema = manifest.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("a premium manifest of schema " + schema + "; this reads " + SCHEMA);
        }
        var cards = new TreeMap<Integer, PremiumCard>();
        manifest.object("cards").members().forEach((id, value) -> {
            var card = value.asObject();
            if (card.has("error")) {
                return;
            }
            int cardId = Integer.parseInt(id);
            var streams = card.find("streams").filter(JsonObject.class::isInstance).map(JsonValue::asObject);
            cards.put(cardId, new PremiumCard(cardId,
                    streams.flatMap(found -> stream(found, BOARD)),
                    streams.flatMap(found -> stream(found, INSPECT)),
                    card.bool("placeholderArt", false)));
        });
        return new PremiumCatalog(cards);
    }

    /// The bake whose manifest is `file`; [#EMPTY] when there is none.
    ///
    /// @throws IOException when it is there and cannot be read
    public static PremiumCatalog read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return EMPTY;
        }
        return of(JsonReader.read(file).asObject());
    }

    /// The card's bake, if it has one without an error.
    public Optional<PremiumCard> card(int cardId) {
        return Optional.ofNullable(cards.get(cardId));
    }

    /// How many cards are baked.
    public int size() {
        return cards.size();
    }

    private static Optional<String> text(JsonValue value) {
        return value instanceof JsonString(var text) ? Optional.of(text) : Optional.empty();
    }

    private static Optional<PremiumStream> stream(JsonObject streams, String profile) {
        return streams.find(profile).filter(JsonObject.class::isInstance).map(JsonValue::asObject)
                .map(stream -> new PremiumStream(stream.string("file"), stream.integer("width"),
                        stream.integer("height"), stream.bool("audio", false),
                        stream.find("poster").flatMap(PremiumCatalog::text)));
    }
}
