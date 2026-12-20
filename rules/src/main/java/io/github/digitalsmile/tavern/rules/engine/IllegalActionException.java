package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Objects;

/// Thrown by `Engine.apply` for an action that is not in `Engine.legalActions` of the state.
/// The state is left unchanged.
public final class IllegalActionException extends RuntimeException {

    private final transient Action action;
    private final String reason;

    public IllegalActionException(Action action, String reason) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(reason, "reason");
        super("illegal action " + action + ": " + reason);
        this.action = action;
        this.reason = reason;
    }

    /// The rejected action.
    public Action action() {
        return action;
    }

    /// Human-readable reason, e.g. `row MELEE is full`.
    public String reason() {
        return reason;
    }
}
