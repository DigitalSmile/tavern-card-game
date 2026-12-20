package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.css.ComputedStyle;
import dev.goldberry.layout.Length;
import dev.goldberry.paint.Box;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widget.style.Paints;
import dev.goldberry.widget.style.Styled;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/// Empty space of a length worked out in code that gives way when its row or column runs short (ADR 0194):
/// it starts at `length` and shrinks, never grows. Beside a [Floating] description it keeps the description
/// level with its card until the page's edge, then lets it slide back onto the page.
///
/// @param length the space it asks for, in logical pixels
public record Give(double length, Attributes attributes) implements Widget.Leaf, Styled, Paints {

    public Give {
        if (!(length >= 0)) {
            throw new IllegalArgumentException("a length of " + length);
        }
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "give";
    }

    @Override
    public String id() {
        return attributes.id();
    }

    @Override
    public Set<String> classes() {
        return attributes.classes();
    }

    @Override
    public Object key() {
        return attributes.key();
    }

    @Override
    public List<Widget> children() {
        return List.of();
    }

    @Override
    public Box render(ComputedStyle style, List<Box> children, Context context) {
        return Box.of().style(style).basis(Length.points((float) length)).shrink(1).grow(0);
    }
}
