package io.github.digitalsmile.gwent.tools.premium.coverage;

import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

/// What the grabber's `index.json` says of the premium videos (ADR 0146): the cards it grabbed, and
/// those of them gwent.one has a premium video for.
///
/// @param cards  every card of the index
/// @param videos the cards whose premium video was grabbed
public record PremiumIndex(Set<Integer> cards, Set<Integer> videos) {

    public PremiumIndex {
        cards = Set.copyOf(cards);
        videos = Set.copyOf(videos);
        if (!cards.containsAll(videos)) {
            throw new IllegalArgumentException("a video of a card the index does not hold");
        }
    }

    /// The index of the grabber's output `dump`.
    ///
    /// @throws NoSuchFileException without an index
    public static PremiumIndex read(Path dump) throws IOException {
        var index = dump.resolve("index.json");
        if (!Files.isRegularFile(index)) {
            throw new NoSuchFileException(index.toString(), null, "no grabber index; run gwent-tools grab first");
        }
        return parse(JsonReader.read(index).asObject());
    }

    /// The index `index`, a parsed `index.json`.
    public static PremiumIndex parse(JsonObject index) {
        var cards = new TreeSet<Integer>();
        var videos = new TreeSet<Integer>();
        index.object("cards").members().forEach((id, value) -> {
            int cardId = Integer.parseInt(id);
            cards.add(cardId);
            boolean video = value.asObject().find("premium").map(JsonValue::asObject)
                    .filter(premium -> premium.bool("available", false))
                    .flatMap(premium -> premium.find("files")).map(JsonValue::asObject)
                    .flatMap(files -> files.find("mp4")).isPresent();
            if (video) {
                videos.add(cardId);
            }
        });
        return new PremiumIndex(cards, videos);
    }
}
