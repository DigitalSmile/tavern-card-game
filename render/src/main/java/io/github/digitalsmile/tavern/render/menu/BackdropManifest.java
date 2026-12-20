package io.github.digitalsmile.tavern.render.menu;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.render.board.art.BoardArtManifest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The menus' backdrops in the art set (ADR 0129): `menu/backdrops.json` beside the art set's own
/// manifest, written by `tavern-tools menu`. Paths in it are relative to the `menu` folder.
///
/// @param backdrops the backdrops whose picture and mask are both there, in the order they show
public record BackdropManifest(List<Backdrop> backdrops) {

    /// The folder in the art set, and the manifest in it.
    public static final String FOLDER = "menu";
    public static final String FILE = "backdrops.json";
    public static final int SCHEMA = 1;

    public BackdropManifest {
        backdrops = List.copyOf(backdrops);
    }

    /// The backdrops of the art set the game finds (`-Dtavern.art`, `TAVERN_ART`, `./assets-local/game`),
    /// empty when there is no art set or it has none.
    ///
    /// @throws IOException when the manifest is there and cannot be read
    public static Optional<BackdropManifest> locate() throws IOException {
        var root = BoardArtManifest.locateRoot();
        return root.isPresent() ? read(root.get()) : Optional.empty();
    }

    /// The backdrops of the art set at `artRoot`; empty when it has no manifest of them or none of
    /// them is whole.
    ///
    /// @throws IOException              when the manifest cannot be read
    /// @throws IllegalArgumentException when it is not of [#SCHEMA]
    public static Optional<BackdropManifest> read(Path artRoot) throws IOException {
        var folder = artRoot.resolve(FOLDER);
        var file = folder.resolve(FILE);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        var json = JsonReader.read(file).asObject();
        int schema = json.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("backdrop manifest schema " + schema + ", expected " + SCHEMA);
        }
        var backdrops = new ArrayList<Backdrop>();
        for (var value : json.array("backdrops").values()) {
            var object = value.asObject();
            var backdrop = new Backdrop(object.string("key"), object.string("name"),
                    folder.resolve(object.string("picture")), folder.resolve(object.string("mask")));
            if (Files.isRegularFile(backdrop.picture()) && Files.isRegularFile(backdrop.mask())) {
                backdrops.add(backdrop);
            }
        }
        return backdrops.isEmpty() ? Optional.empty() : Optional.of(new BackdropManifest(backdrops));
    }
}
