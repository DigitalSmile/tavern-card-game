package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.css.ComputedStyle;
import dev.goldberry.layout.Insets;
import dev.goldberry.layout.Length;
import dev.goldberry.layout.Position;
import dev.goldberry.paint.Box;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widget.style.Paints;
import dev.goldberry.widget.style.Styled;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;

/// `content` floating over a page at a place worked out in code (ADR 0192): the deck builder's card
/// description beside the card under the pointer.
///
/// The box is placed absolutely against its nearest positioned ancestor, by the edges given, and is itself
/// of no size, or spans between two opposite edges when both are given: the content hangs from it, and is drawn as scenery, without an owner, so the pointer goes
/// through it to whatever lies under it. A description over the neighbouring cards then never takes the
/// pointer from them, and never keeps itself open. `content` is laid out absolutely from the box's corner,
/// so the stylesheet gives it its width.
///
/// @param left   the box's distance from the container's left edge, or none
/// @param top    from its top edge, or none
/// @param right  from its right edge, or none
/// @param bottom from its bottom edge, or none
public record Floating(Widget content, OptionalDouble left, OptionalDouble top, OptionalDouble right,
                       OptionalDouble bottom, Attributes attributes) implements Widget.Leaf, Styled, Paints {

    public Floating {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(top, "top");
        Objects.requireNonNull(right, "right");
        Objects.requireNonNull(bottom, "bottom");
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "floating";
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
        return List.of(content);
    }

    @Override
    public Box render(ComputedStyle style, List<Box> children, Context context) {
        var scenery = children.stream().map(Floating::scenery).toArray(Box[]::new);
        // of no size, unless two opposite edges are given: then it spans between them, and its content may be
        // held within it (a `max-height: 100%`)
        var width = left.isPresent() && right.isPresent() ? Length.UNDEFINED : Length.points(0);
        var height = top.isPresent() && bottom.isPresent() ? Length.UNDEFINED : Length.points(0);
        return Box.of().style(style).position(Position.ABSOLUTE)
                .inset(new Insets(edge(top), edge(right), edge(bottom), edge(left)))
                .size(width, height).children(scenery);
    }

    /// `box` and everything in it without an owner: seen, never hit.
    static Box scenery(Box box) {
        var children = box.children() == null ? new Box[0]
                : box.children().stream().map(Floating::scenery).toArray(Box[]::new);
        return box.children(children).owner(null);
    }

    private static Length edge(OptionalDouble value) {
        return value.isPresent() ? Length.points((float) value.getAsDouble()) : Length.UNDEFINED;
    }

    @Override
    public String toString() {
        return "Floating" + Arrays.toString(new Object[]{left, top, right, bottom});
    }
}
