package io.github.digitalsmile.tavern.tournament.run.store;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.tournament.run.Run;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// The Run in a file of its own beside the profile (`run.json`, ADR 0168), written through a temp file and
/// an atomic move as the profile is (ADR 0075). A Run is its own file because it is rewritten after every
/// Match and holds a Match's replay, which the profile need not carry.
///
/// @param file  the Run file
/// @param codec reads and writes it
public record FileRunStore(Path file, RunCodec codec) implements RunStore {

    /// The Run file's name.
    public static final String FILE = "run.json";

    public FileRunStore {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(codec, "codec");
    }

    /// The store beside the profile file `profile`.
    public static FileRunStore beside(Path profile, RunCodec codec) {
        return new FileRunStore(profile.toAbsolutePath().resolveSibling(FILE), codec);
    }

    @Override
    public Optional<Run> load() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(codec.read(JsonReader.read(file)));
        } catch (IOException | JsonException e) {
            throw new RunStoreException("cannot read the Run " + file + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void save(Run run) {
        try {
            JsonWriter.writeFile(file, codec.write(run));
        } catch (IOException e) {
            throw new RunStoreException("cannot write the Run " + file, e);
        }
    }

    @Override
    public void delete() {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new RunStoreException("cannot delete the Run " + file, e);
        }
    }
}
