package io.github.digitalsmile.tavern.net.lobby.save;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.codec.WireException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/// Paused games as files of a directory (ADR 0232): `<game id>.json`, written through a temp file and an atomic
/// move as the Run file is. A game's name is its id, so a game paused again replaces its file.
///
/// @param directory where the files are
/// @param codec     reads and writes them
public record FileGameStore(Path directory, SavedGameCodec codec) implements GameStore {

    private static final String SUFFIX = ".json";
    private static final Pattern NAME = Pattern.compile("[0-9a-f-]{36}");

    public FileGameStore {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(codec, "codec");
    }

    public FileGameStore(Path directory) {
        this(directory, new SavedGameCodec());
    }

    @Override
    public String save(SavedGame game) {
        var name = game.id().toString();
        try {
            Files.createDirectories(directory);
            JsonWriter.writeFile(file(name), codec.write(game));
        } catch (IOException e) {
            throw new GameStoreException("cannot write the game " + name + " to " + directory, e);
        }
        return name;
    }

    @Override
    public SavedGame load(String name) {
        if (!NAME.matcher(name).matches()) {
            throw new GameStoreException("no game named '" + name + "'");
        }
        var file = file(name);
        if (!Files.exists(file)) {
            throw new GameStoreException("no game " + name + " in " + directory);
        }
        try {
            return codec.read(JsonReader.read(file));
        } catch (IOException | JsonException | WireException e) {
            throw new GameStoreException("cannot read the game " + file + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> names() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (var files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(SUFFIX))
                    .map(name -> name.substring(0, name.length() - SUFFIX.length()))
                    .filter(name -> NAME.matcher(name).matches()).sorted().toList();
        } catch (IOException e) {
            throw new GameStoreException("cannot list " + directory, e);
        }
    }

    private Path file(String name) {
        return directory.resolve(name + SUFFIX);
    }
}
