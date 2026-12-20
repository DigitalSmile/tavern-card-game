package io.github.digitalsmile.tavern.app.theme.kit;

import dev.goldberry.css.image.StyleImages;
import dev.goldberry.image.Image;
import dev.goldberry.image.ImageAddress;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.slice.NinePatch;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/// A sprite of the owner's UI kit cut in nine for a painter (ADR 0164): the plates painted over the board,
/// which follow the 3D scene and so are no boxes a stylesheet could dress. Drawn by Goldberry's
/// `Frame.drawNineSlice` with the stylesheet's own rules, so a plate here and a `kit-border` there look
/// alike. Its picture comes from the toolkit's picture cache, the decode the stylesheet and the loading
/// screen share (ADR 0134).
///
/// @param sprite  the sprite, which must be cut in nine
/// @param picture its decoded picture, empty while it is still on its way
public record KitPlate(KitSprite sprite, Supplier<Optional<Image>> picture) {

    public KitPlate {
        Objects.requireNonNull(sprite, "sprite");
        Objects.requireNonNull(picture, "picture");
        if (sprite.slice().isEmpty()) {
            throw new IllegalArgumentException(sprite.key() + " is drawn whole, not cut in nine");
        }
    }

    /// The plate of `sprite`, its picture asked of the toolkit's cache under the address the stylesheet
    /// writes for it.
    public static KitPlate of(KitSprite sprite) {
        var loading = new Loading(sprite);
        return new KitPlate(sprite, loading::get);
    }

    /// How wide each side's pieces are drawn, in logical pixels, when the sprite is drawn `factor` times
    /// its layout size: as `kit-border(KEY factor)` draws them. Whatever a plate holds stands inside these.
    public Sides sides(double factor) {
        var insets = sprite.slice().orElseThrow();
        double size = factor / sprite.scale();
        return new Sides(insets.left() * size, insets.top() * size, insets.right() * size, insets.bottom() * size);
    }

    /// The width of each side's pieces, in logical pixels.
    public record Sides(double left, double top, double right, double bottom) {
    }

    /// The cut for the sprite drawn `factor` times its layout size.
    NinePatch patch(double factor) {
        var insets = sprite.slice().orElseThrow();
        var sides = sides(factor);
        return NinePatch.of(insets.top(), insets.right(), insets.bottom(), insets.left())
                .withWidths(sides.top(), sides.right(), sides.bottom(), sides.left());
    }

    /// Draws the plate over the logical rectangle `(x, y, width, height)`, its sides `factor` times their
    /// layout size, faded to `alpha`.
    ///
    /// @return whether it was drawn: false while the picture is on its way, for the caller to draw what
    ///         stands in for it meanwhile
    public boolean draw(Frame frame, double x, double y, double width, double height, double factor, double alpha) {
        var image = picture.get();
        if (image.isEmpty() || !(width > 0) || !(height > 0)) {
            return false;
        }
        frame.drawNineSlice(image.get(), patch(factor), x, y, width, height, alpha);
        return true;
    }

    /// The picture's load, started on first use and asked again after a failure only on the next run.
    private static final class Loading {

        private final KitSprite sprite;
        private CompletableFuture<Image> future;

        Loading(KitSprite sprite) {
            this.sprite = sprite;
        }

        synchronized Optional<Image> get() {
            if (future == null) {
                future = StyleImages.provider().load(ImageAddress.parse(UiKit.address(sprite.file())));
            }
            return future.isDone() && !future.isCompletedExceptionally() ? Optional.ofNullable(future.getNow(null))
                    : Optional.empty();
        }
    }
}
