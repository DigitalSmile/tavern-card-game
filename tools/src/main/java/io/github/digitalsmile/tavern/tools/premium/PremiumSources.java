package io.github.digitalsmile.tavern.tools.premium;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.tools.common.GrabberIndex;

import java.io.IOException;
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
        return parse(dump, GrabberIndex.read(dump));
    }

    static List<PremiumSource> parse(Path dump, JsonObject index) {
        var sources = new ArrayList<PremiumSource>();
        index.object("cards").members().forEach((id, value) -> {
            var card = value.asObject();
            var video = GrabberIndex.premiumVideo(card);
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
