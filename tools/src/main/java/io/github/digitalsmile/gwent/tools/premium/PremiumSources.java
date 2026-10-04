package io.github.digitalsmile.gwent.tools.premium;

import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// Reads the premium cards out of the grabber's `index.json`: cards whose premium video was
/// grabbed, with their art, in card id order.
public final class PremiumSources {

    private PremiumSources() {
    }

    /// @param dump the grabber's output root (holds `index.json`)
    /// @throws NoSuchFileException without an index
    public static List<PremiumSource> read(Path dump) throws IOException {
        var index = dump.resolve("index.json");
        if (!Files.isRegularFile(index)) {
            throw new NoSuchFileException(index.toString(), null, "no grabber index; run gwent-tools grab first");
        }
        return parse(dump, JsonReader.read(index).asObject());
    }

    static List<PremiumSource> parse(Path dump, JsonObject index) {
        var sources = new ArrayList<PremiumSource>();
        index.object("cards").members().forEach((id, value) -> {
            var card = value.asObject();
            var video = card.find("premium").map(JsonValue::asObject)
                    .filter(p -> p.bool("available", false))
                    .flatMap(p -> p.find("files")).map(JsonValue::asObject)
                    .flatMap(files -> files.find("mp4")).map(JsonValue::asText);
            if (video.isEmpty()) {
                return;
            }
            Optional<Path> art = card.find("art").map(JsonValue::asObject)
                    .flatMap(a -> a.find("max")).map(JsonValue::asObject)
                    .flatMap(max -> max.find("jpg")).map(JsonValue::asText)
                    .map(dump::resolve);
            sources.add(new PremiumSource(Integer.parseInt(id), card.integer("artId"), dump.resolve(video.get()), art));
        });
        sources.sort(Comparator.comparingInt(PremiumSource::cardId));
        return List.copyOf(sources);
    }
}
