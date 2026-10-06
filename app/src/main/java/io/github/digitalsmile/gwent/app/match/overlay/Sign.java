package io.github.digitalsmile.gwent.app.match.overlay;

import java.util.Objects;

/// One shape of the board overlay (ADR 0046), in pixels of the view, centred on `(x, y)`. The
/// [SignLayout] decides them; the [SignPainter] only draws them, in order.
public sealed interface Sign {

    double x();

    double y();

    /// An ellipse with a rim: discs behind numbers, the coin, glows.
    ///
    /// @param rim      the rim's colour; transparent for none
    /// @param rimWidth the rim's width
    record Oval(double x, double y, double rx, double ry, int fill, int rim, double rimWidth) implements Sign {
    }

    /// A rounded rectangle with an edge: score ribbons, plaques, banners.
    record Plate(double x, double y, double width, double height, double radius, int fill, int edge, double edgeWidth)
            implements Sign {
    }

    /// A crown of `size` across: lit with its shade and gem, or unlit in one colour.
    record Crown(double x, double y, double size, int fill, int shade, int gem) implements Sign {
    }

    /// A diamond of `size` corner to corner: the ground of a pile's count.
    record Diamond(double x, double y, double size, int fill, int edge) implements Sign {
    }

    /// Text of `size` centred on `(x, y)`.
    record Label(double x, double y, double size, String text, int ink) implements Sign {
        public Label {
            Objects.requireNonNull(text, "text");
        }
    }
}
