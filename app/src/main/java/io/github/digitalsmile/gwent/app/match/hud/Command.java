package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.Objects;

/// A legal action the human can submit without the board, and its label: what the keys and the
/// turn coin submit (ADR 0125), and the picker's buttons.
public record Command(String label, Action action) {

    public Command {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(action, "action");
    }
}
