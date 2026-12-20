package io.github.digitalsmile.tavern.app.board;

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

/// An opaque region of the overlay: its children handle the pointer first, and whatever they leave
/// stops here instead of falling through to the scene (ADR 0038). Overlay text outside a panel lets
/// the pointer through.
public record HudPanel(List<Widget> children, Attributes attributes)
        implements Widget.Leaf, Styled, Paints, Handles {

    public HudPanel {
        children = List.copyOf(children);
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "hud-panel";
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
    public void onPointer(PointerEvent event) {
        switch (event.kind()) {
            case MOVED, PRESSED, RELEASED, CLICKED, WHEEL -> event.consume();
            case ENTERED, EXITED -> {
            }
        }
    }

    @Override
    public Box render(ComputedStyle style, List<Box> boxes, Context context) {
        return Box.of().style(style).children(boxes.toArray(Box[]::new));
    }
}
