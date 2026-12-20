package io.github.digitalsmile.tavern.tools.menu;

import io.github.digitalsmile.tavern.tools.common.Args;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/// Settings of `tavern-tools menu` (ADR 0129).
///
/// @param source the owner's backdrops as downloaded
/// @param art    the prepared art set; the backdrops go to its `menu` folder
public record MenuConfig(Path source, Path art) {

    public static final Path SOURCE = Path.of("assets-local", "menu");
    public static final Path ART = Path.of("assets-local", "game");

    private static final Set<String> OPTIONS = Set.of("source", "art");

    public static MenuConfig fromArgs(List<String> argv) {
        return fromArgs(argv, Path.of(""));
    }

    static MenuConfig fromArgs(List<String> argv, Path directory) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        return new MenuConfig(args.path("source").orElseGet(() -> preferred(directory, SOURCE)),
                args.path("art").orElseGet(() -> preferred(directory, ART)));
    }

    private static Path preferred(Path directory, Path path) {
        var local = directory.resolve(path);
        var legacy = directory.resolve("assets").resolve(path.getFileName());
        return Files.notExists(local) && Files.isDirectory(legacy) ? legacy : local;
    }

    public static String usage() {
        return """
                Usage: tavern-tools menu [options]

                Prepares the menus' painted backdrops (ADR 0129): each picture of the source folder
                copied into the art set's menu folder under its key, its JPEG data under a .jpg name
                (the downloads are JPEG named .png), a mask of what moves in it (red the flames,
                green the firelight, at a quarter of its size) and menu/backdrops.json listing them
                in the order of their names.

                  --source <dir>  the downloads (default: assets-local/menu)
                  --art <dir>     the prepared art set (default: assets-local/game)
                """;
    }
}
