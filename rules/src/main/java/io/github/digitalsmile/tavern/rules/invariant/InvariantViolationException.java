package io.github.digitalsmile.tavern.rules.invariant;

import java.util.List;

/// Thrown by [InvariantChecker#requireValid] when a state breaks invariants.
public final class InvariantViolationException extends IllegalStateException {

    private final transient List<InvariantViolation> violations;

    public InvariantViolationException(List<InvariantViolation> violations) {
        var copy = List.copyOf(violations);
        super("invariant violations: " + copy);
        this.violations = copy;
    }

    /// The violations found, at least one.
    public List<InvariantViolation> violations() {
        return violations;
    }
}
