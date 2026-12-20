package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.css.ComputedStyle;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.handler.Handles;
import dev.goldberry.input.handler.Located;
import dev.goldberry.paint.Box;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widget.style.Paints;
import dev.goldberry.widget.style.Styled;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/// A box around `content` that is told where the last frame painted it, and hears the secondary button
/// pressed on it (ADR 0192): the deck builder's grid cards, whose description floats beside them and whose
/// right click opens their details.
///
/// `at` runs once a frame whenever the box moved, with its painted rectangle in the window's logical
/// coordinates; it must not change what is built, or the frame after would report a new place again.
/// Neither hook consumes anything, so the content's own presses go on as before.
public record Spot(Widget content, Consumer<LogicalRect> at, Runnable secondary, Attributes attributes)
        implements Widget.Leaf, Styled, Paints, Handles, Located {

    public Spot {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(secondary, "secondary");
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "spot";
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
    public void located(LogicalRect self, LogicalRect clip) {
        at.accept(self);
    }

    @Override
    public void onPointer(PointerEvent event) {
        if (event.kind() == PointerEvent.Kind.PRESSED && event.button() == PointerEvent.Button.SECONDARY) {
            secondary.run();
        }
    }

    @Override
    public Box render(ComputedStyle style, List<Box> children, Context context) {
        return Box.of().style(style).children(children.toArray(Box[]::new));
    }
}
