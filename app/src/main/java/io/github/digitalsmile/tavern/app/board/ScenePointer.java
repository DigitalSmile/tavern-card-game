package io.github.digitalsmile.tavern.app.board;

import dev.goldberry.input.event.KeyEvent;
import dev.goldberry.input.event.PointerEvent;

/// What the scene hears of the pointer: only what no widget over it consumed (ADR 0038).
public interface ScenePointer {

    /// The pointer is over the scene at `point`.
    void moved(ScenePoint point);

    /// The pointer is not over the scene: it left the window, or a widget over the scene took it.
    void left();

    /// A click (press and release on the same spot) at `point`. Also sent after a drag that ended
    /// over the scene; a pointer that drags ignores the click that follows (ADR 0045).
    void clicked(PointerEvent.Button button, ScenePoint point);

    /// A button went down over the scene at `point`.
    default void pressed(PointerEvent.Button button, ScenePoint point) {
    }

    /// The pointer moved to `point` with a button held, `dx`, `dy` pixels from where it went down.
    default void dragged(ScenePoint point, float dx, float dy) {
    }

    /// The button came up at `point`, wherever the press began over the scene.
    default void released(PointerEvent.Button button, ScenePoint point) {
    }

    /// A key went down or up while the keyboard is anywhere in the scene's screen, before any widget
    /// there hears it (ADR 0091); returns whether the scene took it. None are taken by default.
    default boolean key(KeyEvent event) {
        return false;
    }

    /// The keyboard came into the scene's screen, or left it (ADR 0091).
    default void focusWithin(boolean within) {
    }
}
