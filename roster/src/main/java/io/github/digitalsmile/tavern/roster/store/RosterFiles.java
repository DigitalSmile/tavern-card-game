package io.github.digitalsmile.tavern.roster.store;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/// Where the roster's data files come from (ADR 0107): this module's resources, or a directory of the same
/// layout (`deck/pool.json`, `deck/<id>.json`, `character/roster.json`, `character/<id>.json`,
/// `calibration.json`) named by the system property `tavern.roster`. The calibration bundle runs on such a
/// directory, so its decks can be edited and its tuned Budgets written without building the game again.
public final class RosterFiles {

    /// The system property naming a roster directory.
    public static final String PROPERTY = "tavern.roster";

    private static final String RESOURCES = "/io/github/digitalsmile/tavern/roster/";

    private RosterFiles() {
    }

    /// The roster directory `tavern.roster` names, if any.
    public static Optional<Path> directory() {
        return Optional.ofNullable(System.getProperty(PROPERTY)).filter(value -> !value.isBlank()).map(Path::of);
    }

    /// The file `name` (`deck/pool.json`) of the roster directory, or of the resources when there is none.
    ///
    /// @throws JsonException when it is missing or not JSON
    public static JsonValue read(String name) {
        return read(name, directory());
    }

    /// The file `name` of `directory`, or of the resources when it is empty.
    ///
    /// @throws JsonException when it is missing or not JSON
    static JsonValue read(String name, Optional<Path> directory) {
        if (directory.isPresent()) {
            var file = directory.get().resolve(name);
            if (!Files.isRegularFile(file)) {
                throw new JsonException("no roster file " + file);
            }
            try {
                return JsonReader.parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        try (var in = RosterFiles.class.getResourceAsStream(RESOURCES + name)) {
            if (in == null) {
                throw new JsonException("no resource " + name);
            }
            return JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
