package io.github.digitalsmile.tavern.tools.common;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

/// The grabber's card index (`index.json` below its output root, `docs/tools/grabber.md`) as the
/// other tools read it: the premium bake and its coverage report, the cue check.
public final class GrabberIndex {

    /// The index's file name below the grabber's output root.
    public static final String FILE = "index.json";

    private GrabberIndex() {
    }

    /// The index below `dump`.
    ///
    /// @throws NoSuchFileException when there is none: the grabber has not run
    public static JsonObject read(Path dump) throws IOException {
        var index = dump.resolve(FILE);
        if (!Files.isRegularFile(index)) {
            throw new NoSuchFileException(index.toString(), null, "no grabber index; run tavern-tools grab first");
        }
        return JsonReader.read(index).asObject();
    }

    /// The grabbed premium video of the index's entry `card`: its `mp4` file, relative to the output
    /// root; empty when the card database has none or it was not grabbed.
    public static Optional<String> premiumVideo(JsonObject card) {
        return card.find("premium").map(JsonValue::asObject)
                .filter(premium -> premium.bool("available", false))
                .flatMap(premium -> premium.find("files")).map(JsonValue::asObject)
                .flatMap(files -> files.find("mp4")).map(JsonValue::asText);
    }
}
