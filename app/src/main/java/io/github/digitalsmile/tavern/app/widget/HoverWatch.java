package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.css.ComputedStyle;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.handler.Handles;
import dev.goldberry.paint.Box;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widget.style.Paints;
import dev.goldberry.widget.style.Styled;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/// A box around `content` that runs `pointed` whenever the pointer comes onto it or moves over it
/// (ADR 0151): the card picker reads out the card under the pointer. It consumes nothing, so the
/// content's own presses and the pointer's moves go on as before: Goldberry lets an event bubble from
/// the box hit through its ancestors, this one among them, until one consumes it.
///
/// `pointed` runs on every move, so it should do nothing when it already points there.
public record HoverWatch(Widget content, Runnable pointed, Attributes attributes)
        implements Widget.Leaf, Styled, Paints, Handles {

    public HoverWatch {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(pointed, "pointed");
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "hover-watch";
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
    public void onPointer(PointerEvent event) {
        if (event.kind() == PointerEvent.Kind.ENTERED || event.kind() == PointerEvent.Kind.MOVED) {
            pointed.run();
        }
    }

    @Override
    public Box render(ComputedStyle style, List<Box> children, Context context) {
        return Box.of().style(style).children(children.toArray(Box[]::new));
    }
}
