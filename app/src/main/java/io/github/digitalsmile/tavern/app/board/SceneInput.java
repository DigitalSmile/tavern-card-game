package io.github.digitalsmile.tavern.app.board;

import dev.goldberry.css.ComputedStyle;
import dev.goldberry.input.event.KeyEvent;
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

/// The pointer's fall-through to the board (plan section 2, point 4; ADR 0038): a box around the scene's
/// `canvas3d` and the widgets drawn over it, which hands the scene every pointer event the widgets
/// left alone.
///
/// Goldberry's router hit-tests the topmost box, then lets the event bubble from it through its
/// ancestors until one consumes it. This widget is the ancestor of both the canvas and the overlay,
/// so a click on a button stops at the button, and a click on the board, or on overlay text that
/// handles nothing, reaches the scene here. Hover is decided per move: the capture phase, which runs
/// before any widget, clears it; the bubble phase, which runs only if no widget consumed the move,
/// sets it again. A [HudPanel] that swallows the move therefore leaves no stale hover behind it.
///
/// A press takes Goldberry's implicit pointer capture until the release, so a drag that began over
/// the scene keeps reaching it here, over the widgets too ([ScenePointer#dragged], ADR 0045).
///
/// It must be the same size as the canvas, since positions are fractions of its own box.
///
/// It also takes the keyboard (ADR 0091): it can be focused, and as the ancestor of every widget of
/// the screen it hears each key, down and up, in the capture phase, before a focused button would.
/// Window accelerators hear presses only, once per key held (ADR 0108); a key held, such as Space to
/// pass, needs both.
public record SceneInput(Widget content, ScenePointer pointer, Attributes attributes)
        implements Widget.Leaf, Styled, Paints, Handles {

    public SceneInput {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(pointer, "pointer");
        Objects.requireNonNull(attributes, "attributes");
    }

    @Override
    public String cssType() {
        return "scene-input";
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
    public void onPointerCapture(PointerEvent event) {
        if (event.kind() == PointerEvent.Kind.MOVED) {
            pointer.left();
        }
    }

    @Override
    public void onPointer(PointerEvent event) {
        switch (event.kind()) {
            case MOVED -> {
                if (Float.isNaN(event.dragX())) {
                    pointer.moved(ScenePoint.of(event.local()));
                } else {
                    pointer.dragged(ScenePoint.of(event.local()), event.dragX(), event.dragY());
                }
            }
            case ENTERED -> pointer.moved(ScenePoint.of(event.local()));
            case EXITED -> pointer.left();
            case PRESSED -> pointer.pressed(event.button(), ScenePoint.of(event.local()));
            case RELEASED -> pointer.released(event.button(), ScenePoint.of(event.local()));
            case CLICKED -> {
                pointer.clicked(event.button(), ScenePoint.of(event.local()));
                event.consume();
            }
            case WHEEL -> {
            }
        }
    }

    @Override
    public boolean isFocusable() {
        return true;
    }

    @Override
    public void onKeyCapture(KeyEvent event) {
        if (pointer.key(event)) {
            event.consume();
        }
    }

    @Override
    public void onFocusWithin(boolean within, boolean fromKeyboard) {
        pointer.focusWithin(within);
    }

    @Override
    public Box render(ComputedStyle style, List<Box> children, Context context) {
        return Box.of().style(style).children(children.toArray(Box[]::new));
    }
}
