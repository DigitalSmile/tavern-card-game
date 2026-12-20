package io.github.digitalsmile.tavern.app.match.pick;

import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.rules.action.Action;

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
/// @param details  what the picker's pane says about it (ADR 0151): its kind, ability and keywords;
///                 empty where a card is only shown (the graveyard browser, the cards played)
public record PickCard(int instance, int cardId, String name, CardDetails.Stats stats, Optional<Action> action,
                       Optional<CardDetails> details) {

    /// [#instance] of a Create effect's offer.
    public static final int OFFER = -1;

    public PickCard {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(details, "details");
    }

    /// A card shown without its details.
    public PickCard(int instance, int cardId, String name, CardDetails.Stats stats, Optional<Action> action) {
        this(instance, cardId, name, stats, action, Optional.empty());
    }

    /// A card the picker reads out: its name and numbers from `details`.
    public PickCard(int instance, CardDetails details, Optional<Action> action) {
        this(instance, details.cardId(), details.name(), details.stats(), action, Optional.of(details));
    }
}
