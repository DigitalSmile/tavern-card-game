package io.github.digitalsmile.gwent.tools.atlas;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/// Settings of a frame-set bake.
///
/// @param dump     grabber output root (holds `ui/` and `cardbacks/`)
/// @param out      directory for the atlas pages, `manifest.json` and `preview.png`
/// @param pageSize largest page side, a power of two
/// @param gutter   pixels of repeated edge around each sprite
public record AtlasConfig(Path dump, Path out, int pageSize, int gutter) {

    public static final int DEFAULT_PAGE_SIZE = 4096;
    public static final int DEFAULT_GUTTER = 2;

    private static final Set<String> OPTIONS = Set.of("dump", "out", "page-size", "gutter");

    public AtlasConfig {
        if (pageSize < 64 || Integer.bitCount(pageSize) != 1) {
            throw new UsageException("--page-size must be a power of two of at least 64, got " + pageSize);
        }
        if (gutter < 0 || gutter > 16) {
            throw new UsageException("--gutter must be between 0 and 16, got " + gutter);
        }
    }

    public static AtlasConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        var dump = args.path("dump").orElse(Path.of("dump"));
        return new AtlasConfig(
                dump,
                args.path("out").orElse(dump.resolve("atlas")),
                args.integer("page-size", DEFAULT_PAGE_SIZE),
                args.integer("gutter", DEFAULT_GUTTER));
    }

    public static String usage() {
        return """
                Usage: gwent-tools atlas [options]

                Bakes the grabbed frame set into atlases (ADR 0040): card-face layers (borders,
                banners, provision plates, trinkets, rarity gems, leader ability icons), the
                pre-drawn numbers, the card backs and the HUD icons. Every sprite is trimmed to its
                visible pixels; manifest.json records its page rectangle and its place on the
                card. preview.png shows sample faces drawn from the atlases alone.

                  --dump <dir>        grabber output root (default: ./dump)
                  --out <dir>         output directory (default: <dump>/atlas)
                  --page-size <px>    largest page side, a power of two (default: 4096)
                  --gutter <px>       repeated edge around each sprite (default: 2)
                """;
    }
}
