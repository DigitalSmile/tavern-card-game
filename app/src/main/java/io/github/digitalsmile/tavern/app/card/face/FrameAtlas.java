package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.image.Image;
import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;

import java.io.IOException;
import java.lang.ref.SoftReference;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The baked frame set as the face composer reads it (ADR 0040, ADR 0049): the manifest, and each
/// page decoded on first use and scaled once to the size a face is composed at. Only the scaled
/// pages are kept, softly: the full-size pages (a 4096² RGBA page is 64 MiB) are dropped as soon as
/// they are scaled.
public final class FrameAtlas {

    private final Path dir;
    private final AtlasManifest manifest;
    private final Map<Scaled, SoftReference<Image>> pages = new HashMap<>();

    /// The page `index` of `atlas` at `width` × `height`.
    private record Scaled(AtlasKind atlas, int index, int width, int height) {
    }

    FrameAtlas(Path dir, AtlasManifest manifest) {
        this.dir = Objects.requireNonNull(dir, "dir");
        this.manifest = Objects.requireNonNull(manifest, "manifest");
    }

    /// The frame set baked into `dir` (`manifest.json` and its pages).
    public static FrameAtlas read(Path dir) throws IOException {
        return new FrameAtlas(dir, AtlasManifest.read(dir.resolve("manifest.json")));
    }

    public AtlasManifest manifest() {
        return manifest;
    }

    public Optional<BakedSprite> sprite(String key) {
        return manifest.sprite(key);
    }

    /// Page `index` of `atlas` scaled by `sx` × `sy` (Lanczos, a downscale), decoded on first use.
    public synchronized Image page(AtlasKind atlas, int index, double sx, double sy) {
        var page = manifest.pages(atlas).get(index);
        var key = new Scaled(atlas, index, Math.max(1, (int) Math.round(page.width() * sx)),
                Math.max(1, (int) Math.round(page.height() * sy)));
        var held = pages.get(key);
        var image = held == null ? null : held.get();
        if (image == null) {
            image = Image.decode(dir.resolve(page.file())).scaled(key.width(), key.height());
            pages.put(key, new SoftReference<>(image));
        }
        return image;
    }
}
