package io.github.digitalsmile.tavern.app.match.overlay;

import java.util.Objects;

/// One shape of the board overlay (ADR 0046, ADR 0056), in pixels of the view, centred on `(x, y)`.
/// The [SignLayout] decides them; the [SignPainter] only draws them, in order.
public sealed interface Sign {

    double x();

    double y();

    /// A rounded rectangle with an edge: plaques, banners.
    record Plate(double x, double y, double width, double height, double radius, int fill, int edge, double edgeWidth)
            implements Sign {
    }

    /// Text of `size` centred on `(x, y)`.
    record Label(double x, double y, double size, String text, int ink) implements Sign {
        public Label {
            Objects.requireNonNull(text, "text");
        }
    }
}
