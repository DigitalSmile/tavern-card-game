package io.github.digitalsmile.tavern.host.seat;

import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.List;
import java.util.Objects;

/// The host asks `seat` to act after the View `sequence`; `legalActions` name cards by the Seat's
/// View aliases.
public record Prompt(Seat seat, int sequence, List<Action> legalActions) {

    public Prompt {
        Objects.requireNonNull(seat, "seat");
        legalActions = List.copyOf(legalActions);
        if (legalActions.isEmpty()) {
            throw new IllegalArgumentException("a prompt without legal actions");
        }
    }
}
