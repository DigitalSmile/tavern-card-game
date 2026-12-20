package io.github.digitalsmile.tavern.app.keys;

/// A screen's answer to the [Control]s (ADR 0087).
@FunctionalInterface
public interface KeyHandler {

    /// Does what `control` asks for here; returns whether it did anything, so that a handler under
    /// it is not asked.
    boolean handle(Control control);
}
