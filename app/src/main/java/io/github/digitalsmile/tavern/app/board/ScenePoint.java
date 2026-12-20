package io.github.digitalsmile.tavern.app.board;

import dev.goldberry.input.event.PointerEvent;

/// A pointer position over the scene: fractions of the view from its top left, and the view's
/// aspect, which is what [io.github.digitalsmile.tavern.render.scene.BoardScene#pick] takes.
public record ScenePoint(double fx, double fy, double aspect) {

    /// Where `local`, a handler's own box, says the pointer is. A box not laid out yet reads as a
    /// square.
    public static ScenePoint of(PointerEvent.Local local) {
        var aspect = local.width() > 0 && local.height() > 0 ? local.width() / (double) local.height() : 1;
        return new ScenePoint(local.fractionX(), local.fractionY(), aspect);
    }
}
