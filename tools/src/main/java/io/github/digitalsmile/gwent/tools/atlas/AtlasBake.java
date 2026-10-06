package io.github.digitalsmile.gwent.tools.atlas;

import io.github.digitalsmile.gwent.tools.atlas.bake.AtlasPacker;
import io.github.digitalsmile.gwent.tools.atlas.bake.LoadedSprite;
import io.github.digitalsmile.gwent.tools.atlas.bake.PngFiles;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Blank;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Loaded;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Missing;
import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.FrameCatalog;
import io.github.digitalsmile.gwent.tools.atlas.catalog.SpriteSpec;
import io.github.digitalsmile.gwent.tools.atlas.manifest.AtlasManifest;
import io.github.digitalsmile.gwent.tools.atlas.manifest.AtlasPage;
import io.github.digitalsmile.gwent.tools.atlas.manifest.BakedSprite;
import io.github.digitalsmile.gwent.tools.atlas.preview.FacePreview;
import io.github.digitalsmile.gwent.tools.atlas.preview.FaceSample;
import io.github.digitalsmile.gwent.tools.premium.face.CardFace;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/// `gwent-tools atlas` (ADR 0040): bakes the grabbed frame set into atlases, writes their
/// manifest, and draws sample faces from the result.
public final class AtlasBake {

    /// Name of the manifest below the output directory.
    public static final String MANIFEST = "manifest.json";
    /// Name of the sample faces below the output directory.
    public static final String PREVIEW = "preview.png";
    /// Scale of the sample faces against card space.
    static final double PREVIEW_SCALE = 0.4;

    private static final Path ART = Path.of("art", "max");

    private final AtlasConfig config;
    private final PrintStream log;

    public AtlasBake(AtlasConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var specs = FrameCatalog.of(config.dump());
        var loader = new SpriteLoader(config.dump());
        var byAtlas = new EnumMap<AtlasKind, List<LoadedSprite>>(AtlasKind.class);
        var missing = new TreeMap<String, List<String>>();
        for (var spec : specs) {
            switch (loader.load(spec)) {
                case Loaded(var sprite) -> byAtlas.computeIfAbsent(spec.atlas(), _ -> new ArrayList<>()).add(sprite);
                case Missing() -> missing.put(spec.key(), tried(spec));
                case Blank(var source) -> missing.put(spec.key(), List.of(source + " (transparent)"));
            }
        }
        if (byAtlas.isEmpty()) {
            throw new IOException("no frame set below " + config.dump().toAbsolutePath()
                    + "; run `gwent-tools grab` first");
        }

        Files.createDirectories(config.out());
        var packer = new AtlasPacker(config.pageSize(), config.gutter());
        var pages = new ArrayList<AtlasPage>();
        var sprites = new ArrayList<BakedSprite>();
        for (var entry : byAtlas.entrySet()) {
            var packed = packer.pack(entry.getKey(), entry.getValue());
            for (int i = 0; i < packed.pages().size(); i++) {
                PngFiles.write(packed.images().get(i).toImage(), config.out().resolve(packed.pages().get(i).file()));
            }
            pages.addAll(packed.pages());
            sprites.addAll(packed.sprites());
        }
        var manifestFile = config.out().resolve(MANIFEST);
        new AtlasManifest(config.gutter(), pages, sprites, missing).write(manifestFile);

        var written = AtlasManifest.read(manifestFile);
        summary(written, preview(written));
        return 0;
    }

    /// Draws the sample faces from the written pages and manifest; the keys they lacked.
    private List<String> preview(AtlasManifest manifest) throws IOException {
        var cache = new HashMap<String, BufferedImage>();
        var preview = new FacePreview(manifest, (atlas, index) -> cache.computeIfAbsent(atlas.key() + "-" + index, _ -> {
            var page = manifest.pages(atlas).get(index);
            try {
                return PngFiles.read(config.out().resolve(page.file()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }));
        var abilityIcon = manifest.sprites().stream()
                .map(BakedSprite::key)
                .filter(k -> k.startsWith("ability_icon."))
                .map(k -> k.substring("ability_icon.".length()))
                .findFirst();
        var samples = FaceSample.standard(abilityIcon);
        var arts = arts(samples.size());
        var faces = new ArrayList<BufferedImage>();
        var lacking = new ArrayList<String>();
        for (int i = 0; i < samples.size(); i++) {
            var face = preview.draw(samples.get(i), i < arts.size() ? Optional.of(arts.get(i)) : Optional.empty(),
                    PREVIEW_SCALE);
            faces.add(face.image());
            lacking.addAll(face.missing());
        }
        PngFiles.write(CardFace.sideBySide(16, faces.toArray(BufferedImage[]::new)), config.out().resolve(PREVIEW));
        return lacking.stream().distinct().sorted().toList();
    }

    /// The first `count` grabbed arts, when there are any, as backgrounds of the sample faces.
    private List<BufferedImage> arts(int count) throws IOException {
        var dir = config.dump().resolve(ART);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Path> files;
        try (Stream<Path> list = Files.list(dir)) {
            files = list.filter(Files::isRegularFile).sorted().limit(count).toList();
        }
        var arts = new ArrayList<BufferedImage>();
        for (var file : files) {
            arts.add(PngFiles.read(file));
        }
        return arts;
    }

    private void summary(AtlasManifest manifest, List<String> previewMissing) throws IOException {
        log.printf("Frame set from %s baked into %s%n", config.dump().toAbsolutePath(), config.out().toAbsolutePath());
        for (var atlas : AtlasKind.values()) {
            var pages = manifest.pages(atlas);
            if (pages.isEmpty()) {
                continue;
            }
            long count = manifest.sprites().stream().filter(s -> s.atlas() == atlas).count();
            long bytes = 0;
            var sizes = new ArrayList<String>();
            for (var page : pages) {
                bytes += Files.size(config.out().resolve(page.file()));
                sizes.add(page.width() + "×" + page.height());
            }
            log.printf("  %-8s %3d sprites  %d page(s) %s  %.1f MiB%n", atlas.key(), count, pages.size(),
                    String.join(", ", sizes), bytes / (1024.0 * 1024.0));
        }
        log.printf("Missing from the dump: %d%n", manifest.missing().size());
        manifest.missing().forEach((key, tried) -> log.printf("  %-24s %s%n", key, String.join(", ", tried)));
        log.printf("Preview: %s%s%n", config.out().resolve(PREVIEW),
                previewMissing.isEmpty() ? "" : " (lacking " + String.join(", ", previewMissing) + ")");
    }

    private static List<String> tried(SpriteSpec spec) {
        return spec.candidates().stream().map(p -> p.toString().replace('\\', '/')).toList();
    }
}
