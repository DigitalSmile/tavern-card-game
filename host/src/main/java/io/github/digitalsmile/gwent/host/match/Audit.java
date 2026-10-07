package io.github.digitalsmile.gwent.host.match;

import io.github.digitalsmile.gwent.rules.state.GameState;

/// A trusted check of the host's real state, after the start and after every applied Intent: the
/// sim's invariants, a test's look behind the Views. Never given to a Seat; it must not change
/// `state`.
@FunctionalInterface
public interface Audit {

    /// Throws if `state` is wrong.
    void check(GameState state);
}
