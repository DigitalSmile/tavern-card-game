package io.github.digitalsmile.tavern.app.cursor;

import dev.goldberry.image.Image;
import dev.goldberry.input.cursor.CursorImage;
import dev.goldberry.render.Cursor;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

/// The owner's cursors (ADR 0135): `assets-local/cursors/cursors.json` (schema 1), nine shapes drawn for
/// the game, each at 32, 48, 64 and 96 pixels with its hotspot at each size. Each is named by its CSS
/// keyword, which is the name of Goldberry's [Cursor] shape it stands for.
///
/// The game hands Goldberry every size of every shape ([#images()], ADR 0164): `cursor: grab` in a
/// stylesheet and the toolkit's own `pointer` and `text` then show the owner's pictures, and a shape
/// the set does not draw stays the platform's.
///
/// @param root    the folder of the pictures
/// @param cursors the shapes, in the file's order
public record CursorSet(Path root, List<GameCursor> cursors) {

    /// The manifest's schema this reads, and its name.
    public static final int SCHEMA = 1;
    public static final String FILE = "cursors.json";
    /// The system property that names the folder: `-Dtavern.cursors=<dir>`.
    public static final String PROPERTY = "tavern.cursors";
    /// The environment variable that names it when the property does not.
    public static final String ENVIRONMENT = "TAVERN_CURSORS";

    /// The pixel under the pointer, from the picture's top left.
    public record Hotspot(int x, int y) {
    }

    /// One drawn shape.
    ///
    /// @param shape    Goldberry's shape it stands for
    /// @param files    its picture at each size, in pixels
    /// @param hotspots the pointer's pixel at each size
    public record GameCursor(Cursor shape, Map<Integer, Path> files, Map<Integer, Hotspot> hotspots) {

        public GameCursor {
            Objects.requireNonNull(shape, "shape");
            files = Map.copyOf(files);
            hotspots = Map.copyOf(hotspots);
            if (!files.keySet().equals(hotspots.keySet())) {
                throw new IllegalArgumentException(shape + ": sizes " + files.keySet() + " but hotspots for "
                        + hotspots.keySet());
            }
        }

        /// The size to show at `pixels` (the logical size times the display's scale): the smallest
        /// drawn at least that large, else the largest.
        public int size(double pixels) {
            return files.keySet().stream().filter(size -> size >= pixels).min(Comparator.naturalOrder())
                    .orElseGet(() -> files.keySet().stream().max(Comparator.naturalOrder()).orElseThrow());
        }
    }

    public CursorSet {
        Objects.requireNonNull(root, "root");
        cursors = List.copyOf(cursors);
    }

    /// The shape standing for `shape`, if the set draws one.
    public Optional<GameCursor> cursor(Cursor shape) {
        return cursors.stream().filter(cursor -> cursor.shape() == shape).findFirst();
    }

    /// Every shape's picture at every size with its hotspot, the sizes smallest first: what
    /// Goldberry's `Application.cursors()` takes, which shows the size the display's scale wants.
    ///
    /// @throws RuntimeException when a picture cannot be read or decoded, or a hotspot is outside it
    public List<CursorImage> images() {
        var images = new ArrayList<CursorImage>();
        for (var cursor : cursors) {
            for (var size : new TreeMap<>(cursor.files()).keySet()) {
                var hotspot = cursor.hotspots().get(size);
                images.add(new CursorImage(cursor.shape(), Image.decode(cursor.files().get(size)), hotspot.x(),
                        hotspot.y()));
            }
        }
        return List.copyOf(images);
    }

    /// The set named by [#PROPERTY], else [#ENVIRONMENT], else `assets-local/cursors` or the legacy
    /// `assets/cursors` in the working directory or its parent, if its manifest is there.
    ///
    /// @throws IOException when the manifest is there and cannot be read
    public static Optional<CursorSet> locate() throws IOException {
        return locate(System::getProperty, System::getenv, Path.of(""));
    }

    static Optional<CursorSet> locate(Function<String, String> properties, Function<String, String> environment,
                                      Path directory) throws IOException {
        var named = Optional.ofNullable(properties.apply(PROPERTY))
                .or(() -> Optional.ofNullable(environment.apply(ENVIRONMENT))).map(Path::of);
        var candidates = named.map(List::of).orElseGet(() -> List.of(directory.resolve("assets-local/cursors"),
                directory.resolve("../assets-local/cursors"), directory.resolve("assets/cursors"),
                directory.resolve("../assets/cursors")));
        for (var candidate : candidates) {
            if (Files.isRegularFile(candidate.resolve(FILE))) {
                return Optional.of(read(candidate));
            }
        }
        return Optional.empty();
    }

    /// The set in `root`; a shape whose pictures are not all there is left out.
    ///
    /// @throws IOException              when the manifest cannot be read
    /// @throws IllegalArgumentException for another schema, or a name that is no Goldberry shape
    public static CursorSet read(Path root) throws IOException {
        var manifest = JsonReader.read(root.resolve(FILE)).asObject();
        if (manifest.integer("schema") != SCHEMA) {
            throw new IllegalArgumentException(root.resolve(FILE) + ": schema " + manifest.integer("schema")
                    + ", not " + SCHEMA);
        }
        var cursors = new ArrayList<GameCursor>();
        for (var value : manifest.array("cursors").values()) {
            cursor(root, value.asObject()).ifPresent(cursors::add);
        }
        return new CursorSet(root, cursors);
    }

    private static Optional<GameCursor> cursor(Path root, JsonObject object) {
        var name = object.string("name");
        var shape = shape(object.string("css", name));
        var files = new TreeMap<Integer, Path>();
        var hotspots = new TreeMap<Integer, Hotspot>();
        for (var entry : object.object("hotspot").members().entrySet()) {
            int size = Integer.parseInt(entry.getKey());
            var file = root.resolve(name + "-" + size + ".png");
            if (!Files.isRegularFile(file)) {
                return Optional.empty();
            }
            var at = entry.getValue().asArray();
            files.put(size, file);
            hotspots.put(size, new Hotspot(at.get(0).asInt(), at.get(1).asInt()));
        }
        return Optional.of(new GameCursor(shape, files, hotspots));
    }

    /// Goldberry's shape of the CSS keyword `css`: `not-allowed` is [Cursor#NOT_ALLOWED].
    static Cursor shape(String css) {
        return Cursor.valueOf(css.toUpperCase(Locale.ROOT).replace('-', '_'));
    }
}
