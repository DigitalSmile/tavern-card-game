package io.github.digitalsmile.tavern.host.seat;

import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Optional;

/// A Seat played from Views alone: it gets its Seat's View of every step and a [Prompt] when it is
/// to act. It answers at once from [#act(Prompt)], or later with an Intent to the host (the local
/// player's clicks, a remote player's frames). Its actions name cards by View aliases.
public non-sealed interface PlayerOccupant extends Occupant {

    /// The Seat's View of one step: the opening, then one per applied Intent.
    void see(View view);

    /// The Seat is to act; an action from `prompt.legalActions()` now, or empty to answer later.
    default Optional<Action> act(Prompt prompt) {
        return Optional.empty();
    }
}
