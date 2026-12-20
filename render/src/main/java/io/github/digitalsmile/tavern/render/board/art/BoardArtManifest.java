package io.github.digitalsmile.tavern.render.board.art;

import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/// The prepared art set's index (board-art.md, ADR 0117): `manifest.json` at the root of
/// `assets-local/game`, every path in it relative to that folder. The boards and the table objects are read
/// here. A board whose four pictures are not all on disk is left out, and the table falls back to the
/// blockout. A board in `boards[]` is read as `{key, ground: {file, normal}, frame: {file, normal,
/// tile_units}}`, a table object in `table[]` as `{key, file}` (ADR 0119); the other members are not.
///
/// @param root   the folder the manifest is in
/// @param boards the boards whose pictures are there
/// @param table  the table objects' pictures that are there
public record BoardArtManifest(Path root, Map<BoardKey, BoardArt> boards, Map<TablePicture, Path> table) {

    /// The manifest's schema this reads.
    public static final int SCHEMA = 1;
    public static final String FILE = "manifest.json";
    /// The system property that names the art set's folder: `-Dtavern.art=<dir>`.
    public static final String PROPERTY = "tavern.art";
    /// The environment variable that names it when the property does not.
    public static final String ENVIRONMENT = "TAVERN_ART";
    /// The frame tile when a board names none: three of the rail's widths (board-art.md 5).
    static final float DEFAULT_TILE = 0.66f;

    public BoardArtManifest {
        Objects.requireNonNull(root, "root");
        boards = Map.copyOf(boards);
        table = Map.copyOf(table);
    }

    /// A manifest of boards alone.
    public BoardArtManifest(Path root, Map<BoardKey, BoardArt> boards) {
        this(root, boards, Map.of());
    }

    /// Whether every table object's picture is there: the signs wear them all or none.
    public boolean hasTable() {
        return table.size() == TablePicture.values().length;
    }

    public Optional<BoardArt> board(BoardKey key) {
        return Optional.ofNullable(boards.get(key));
    }

    /// The art set named by [#PROPERTY], else [#ENVIRONMENT], else `assets-local/game` or the legacy
    /// `assets/game` in the working directory or its parent, if its manifest is there.
    ///
    /// @throws IOException when the manifest is there and cannot be read
    public static Optional<BoardArtManifest> locate() throws IOException {
        return locate(System::getProperty, System::getenv);
    }

    static Optional<BoardArtManifest> locate(Function<String, String> properties, Function<String, String> environment)
            throws IOException {
        var found = locateRoot(properties, environment, Path.of(""));
        return found.isPresent() ? Optional.of(read(found.get())) : Optional.empty();
    }

    /// The folder of the art set [#locate] reads, if its manifest is there: the UI kit (ADR 0127)
    /// reads its own part of the same manifest.
    public static Optional<Path> locateRoot() {
        return locateRoot(System::getProperty, System::getenv, Path.of(""));
    }

    static Optional<Path> locateRoot(Function<String, String> properties, Function<String, String> environment,
                                     Path directory) {
        var named = Optional.ofNullable(properties.apply(PROPERTY)).or(() -> Optional.ofNullable(environment.apply(ENVIRONMENT)))
                .map(Path::of);
        var candidates = named.map(List::of).orElseGet(() -> List.of(directory.resolve("assets-local/game"),
                directory.resolve("../assets-local/game"), directory.resolve("assets/game"),
                directory.resolve("../assets/game")));
        return candidates.stream().filter(dir -> Files.isRegularFile(dir.resolve(FILE))).findFirst();
    }

    /// The manifest in `root`.
    ///
    /// @throws IOException              when it cannot be read
    /// @throws IllegalArgumentException when it is not a manifest of [#SCHEMA]
    public static BoardArtManifest read(Path root) throws IOException {
        var json = JsonReader.read(root.resolve(FILE)).asObject();
        int schema = json.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("art manifest schema " + schema + ", expected " + SCHEMA);
        }
        var boards = new EnumMap<BoardKey, BoardArt>(BoardKey.class);
        for (var value : json.array("boards").values()) {
            var board = value.asObject();
            var key = BoardKey.of(board.string("key"));
            if (key.isEmpty()) {
                continue;
            }
            var ground = board.object("ground");
            var frame = board.object("frame");
            var art = new BoardArt(key.get(), root.resolve(ground.string("file")), root.resolve(ground.string("normal")),
                    root.resolve(frame.string("file")), root.resolve(frame.string("normal")),
                    frame.find("tile_units").map(BoardArtManifest::number).orElse(DEFAULT_TILE));
            if (Files.isRegularFile(art.ground()) && Files.isRegularFile(art.groundNormal())
                    && Files.isRegularFile(art.frame()) && Files.isRegularFile(art.frameNormal())) {
                boards.put(key.get(), art);
            }
        }
        var table = new EnumMap<TablePicture, Path>(TablePicture.class);
        for (var value : json.find("table").map(JsonValue::asArray).map(array -> array.values()).orElse(List.of())) {
            var object = value.asObject();
            var file = root.resolve(object.string("file"));
            TablePicture.of(object.string("key")).filter(_ -> Files.isRegularFile(file))
                    .ifPresent(picture -> table.put(picture, file));
        }
        return new BoardArtManifest(root, boards, table);
    }

    private static float number(JsonValue value) {
        return switch (value) {
            case JsonNumber number -> (float) number.doubleValue();
            default -> throw new IllegalArgumentException("not a number: " + value);
        };
    }
}
