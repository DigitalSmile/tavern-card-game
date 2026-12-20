package io.github.digitalsmile.tavern.app.card.face;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/// Where the grabbed pictures are (ADR 0049): the root of the asset dump the grabber and the atlas
/// baker write (ADR 0002, ADR 0040), with the art at `art/max/<artId>.jpg` and the frame set's atlases
/// at `atlas/`. It is git-ignored and may be missing: the game then draws simple faces only.
///
/// @param root the dump's directory
public record FaceAssets(Path root) {

    private static final Logger LOG = LoggerFactory.getLogger(FaceAssets.class);

    /// The system property that names the dump: `-Dtavern.assets=<dir>`.
    public static final String PROPERTY = "tavern.assets";
    /// The environment variable that names it when the property does not.
    public static final String ENVIRONMENT = "TAVERN_ASSETS";

    public FaceAssets {
        Objects.requireNonNull(root, "root");
    }

    /// The dump named by [#PROPERTY], else [#ENVIRONMENT], else `./dump` or `../dump`, if it is a
    /// directory.
    public static Optional<FaceAssets> locate() {
        return locate(System::getProperty, System::getenv);
    }

    static Optional<FaceAssets> locate(Function<String, String> properties, Function<String, String> environment) {
        var named = Optional.ofNullable(properties.apply(PROPERTY)).or(() -> Optional.ofNullable(environment.apply(ENVIRONMENT)))
                .map(Path::of);
        var candidates = named.map(List::of).orElse(List.of(Path.of("dump"), Path.of("..", "dump")));
        return candidates.stream().filter(Files::isDirectory).findFirst().map(FaceAssets::new);
    }

    /// The art of `artId` at its largest size, if it was grabbed.
    public Optional<Path> art(int artId) {
        for (var extension : List.of(".jpg", ".png")) {
            var file = root.resolve("art").resolve("max").resolve(artId + extension);
            if (Files.isRegularFile(file)) {
                return Optional.of(file);
            }
        }
        return Optional.empty();
    }

    /// The baked frame set, if it was baked and reads.
    public Optional<FrameAtlas> frameAtlas() {
        return atlas().flatMap(dir -> {
            try {
                return Optional.of(FrameAtlas.read(dir));
            } catch (IOException | RuntimeException e) {
                LOG.warn("cannot read the frame set at {}: {}; cards get no frame", dir, e.getMessage());
                return Optional.empty();
            }
        });
    }

    /// tavern's number font from the site's stylesheet assets, if it was grabbed (ADR 0056).
    public Optional<Path> numberFont() {
        var file = root.resolve("ui").resolve("ss").resolve("font").resolve("gnum.ttf");
        return Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    /// The baked frame set's directory, if it was baked.
    public Optional<Path> atlas() {
        var dir = root.resolve("atlas");
        return Files.isRegularFile(dir.resolve("manifest.json")) ? Optional.of(dir) : Optional.empty();
    }
}
