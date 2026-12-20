package io.github.digitalsmile.tavern.app.character;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.image.ImageLoader;
import dev.goldberry.widgets.core.image.ImageSource;
import dev.goldberry.widgets.core.image.ImageView;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/// A Character's avatar on a page or the match's HUD (ADR 0136): the ring's picture in a box the
/// stylesheet sizes, whole and square. The toolkit's shared loader decodes it off the UI thread, once
/// for the process; the loading screen reads every Character's ahead through [#preload], so the
/// pages show it at once.
public final class AvatarView {

    /// The class every avatar wears.
    public static final String CLASS = "avatar";

    private AvatarView() {
    }

    /// The avatar in `file`, described by `alt` (the Character's name), with the id `id` and
    /// `classes` besides [#CLASS].
    public static ImageView of(Path file, String alt, String id, String... classes) {
        var all = Stream.concat(Stream.of(CLASS), Stream.of(classes)).toArray(String[]::new);
        return new ImageView(ImageSource.file(file), alt).fit(Fit.CONTAIN)
                .withAttributes(Attributes.NONE.id(id).classes(all));
    }

    /// Starts reading `file` into the shared loader the views ask; done when it is read or could not be.
    public static CompletableFuture<?> preload(Path file) {
        return ImageLoader.shared().load(ImageSource.file(file));
    }

    /// Whether `widget` is an avatar showing `file`.
    public static boolean shows(Widget widget, Path file) {
        var key = ImageSource.file(file).key();
        return widget instanceof ImageView view
                && view.variants().stream().anyMatch(variant -> variant.source().key().equals(key));
    }
}
