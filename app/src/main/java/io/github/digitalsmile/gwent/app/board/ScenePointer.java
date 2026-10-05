package io.github.digitalsmile.gwent.app.board;

import dev.goldberry.input.event.PointerEvent;

/// What the scene hears of the pointer: only what no widget over it consumed (ADR 0038).
public interface ScenePointer {

    /// The pointer is over the scene at `point`.
    void moved(ScenePoint point);

    /// The pointer is not over the scene: it left the window, or a widget over the scene took it.
    void left();

    /// A click (press and release on the same spot) at `point`.
    void clicked(PointerEvent.Button button, ScenePoint point);
}
