package io.github.digitalsmile.gwent.app.match.pick;

import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.Objects;
import java.util.Optional;

/// One card the picker shows (ADR 0057).
///
/// @param instance the card on the table, or [#OFFER] for a card that is not there yet
/// @param cardId   its card id, for its face
/// @param name     its name, in the current language
/// @param stats    the numbers on its face
/// @param action   what pressing it does; empty for a card that cannot be picked (no replacement
///                 left in the deck, no swaps left)
public record PickCard(int instance, int cardId, String name, CardDetails.Stats stats, Optional<Action> action) {

    /// [#instance] of a Create effect's offer.
    public static final int OFFER = -1;

    public PickCard {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(action, "action");
    }
}
