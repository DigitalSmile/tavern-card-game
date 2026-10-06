package io.github.digitalsmile.gwent.tools.atlas.bake;

import io.github.digitalsmile.gwent.tools.atlas.catalog.FrameCatalog;
import io.github.digitalsmile.gwent.tools.atlas.catalog.SpriteSpec;
import io.github.digitalsmile.gwent.tools.atlas.image.AlphaBleed;
import io.github.digitalsmile.gwent.tools.atlas.image.Pixels;
import io.github.digitalsmile.gwent.tools.atlas.image.Window;
import io.github.digitalsmile.gwent.tools.geom.Rect;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// Reads a catalogue sprite from the dump: the first candidate file present, trimmed to its alpha
/// bounds, with its place in card space and its transparent pixels bled.
///
/// A sprite whose largest transparent rectangle covers at least [#WINDOW_SHARE] of it and
/// [#MIN_WINDOW_AREA] pixels (a card border around the art) is cut into the pieces around that
/// window, each trimmed again; the window holds no visible pixel, so nothing is lost.
public final class SpriteLoader {

    /// How far the bleed carries colour into transparent pixels: enough for a linear filter and
    /// for a few mip levels later (GB-010).
    public static final int BLEED_PASSES = 8;
    /// Share of a trimmed sprite a transparent window must cover for the sprite to be cut around it.
    public static final double WINDOW_SHARE = 0.25;
    /// Smallest window worth a cut: below it the saving is too small to add pieces for.
    public static final long MIN_WINDOW_AREA = 256 * 256;

    private final Path dump;

    public SpriteLoader(Path dump) {
        this.dump = dump;
    }

    /// What became of a sprite: loaded, or why not.
    public sealed interface Result {
    }

    public record Loaded(LoadedSprite sprite) implements Result {
    }

    /// No candidate file exists.
    public record Missing() implements Result {
    }

    /// The file exists but has no visible pixel.
    public record Blank(String source) implements Result {
    }

    public Result load(SpriteSpec spec) throws IOException {
        for (var candidate : spec.candidates()) {
            var file = dump.resolve(candidate);
            if (!Files.isRegularFile(file)) {
                continue;
            }
            var image = ImageIO.read(file.toFile());
            if (image == null) {
                throw new IOException("not a picture: " + file);
            }
            var source = slashes(candidate);
            var pixels = Pixels.of(image);
            var bounds = pixels.alphaBounds();
            if (bounds.isEmpty()) {
                return new Blank(source);
            }
            var pieces = new ArrayList<LoadedSprite.Piece>();
            for (var part : parts(pixels, bounds.get())) {
                var piece = pixels.crop(part);
                AlphaBleed.apply(piece, BLEED_PASSES);
                var card = spec.cardSpace() ? Optional.of(toCard(part, pixels.width(), pixels.height())) : Optional.<Rect>empty();
                pieces.add(new LoadedSprite.Piece(piece, card));
            }
            return new Loaded(new LoadedSprite(spec, pieces, source));
        }
        return new Missing();
    }

    /// The rectangles of `pixels` to bake: `bounds`, or the trimmed parts around its transparent window.
    static List<Rect> parts(Pixels pixels, Rect bounds) {
        var trimmed = pixels.crop(bounds);
        var window = trimmed.largestTransparentRect();
        long area = window.map(w -> (long) w.width() * w.height()).orElse(0L);
        if (area < MIN_WINDOW_AREA || area < WINDOW_SHARE * bounds.width() * bounds.height()) {
            return List.of(bounds);
        }
        var parts = new ArrayList<Rect>();
        for (var part : Window.around(new Rect(0, 0, bounds.width(), bounds.height()), window.get())) {
            trimmed.crop(part).alphaBounds().ifPresent(inner -> parts.add(new Rect(
                    bounds.x() + part.x() + inner.x(), bounds.y() + part.y() + inner.y(), inner.width(), inner.height())));
        }
        return List.copyOf(parts);
    }

    /// `bounds` of a whole-card picture of `width` × `height`, in card space (992 × 1424). Edges
    /// are rounded separately, so neighbouring parts stay neighbours.
    public static Rect toCard(Rect bounds, int width, int height) {
        double sx = FrameCatalog.CARD_WIDTH / (double) width;
        double sy = FrameCatalog.CARD_HEIGHT / (double) height;
        int left = (int) Math.round(bounds.x() * sx);
        int top = (int) Math.round(bounds.y() * sy);
        int right = (int) Math.round(bounds.right() * sx);
        int bottom = (int) Math.round(bounds.bottom() * sy);
        return new Rect(left, top, right - left, bottom - top);
    }

    private static String slashes(Path path) {
        return path.toString().replace('\\', '/');
    }
}
