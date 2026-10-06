package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.Objects;

/// A button of the HUD: its label and the legal action it submits.
public record Command(String label, Action action) {

    public Command {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(action, "action");
    }
}
