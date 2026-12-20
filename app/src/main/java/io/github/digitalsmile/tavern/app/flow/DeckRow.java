package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.profile.deck.DeckSummary;
import io.github.digitalsmile.tavern.profile.deck.Opened;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;
import java.util.Optional;

/// One free-play deck (ADR 0078; the deck list's row of ADR 0076): the saved deck and what opening it
/// in the builder says.
///
/// @param index    its place in the profile's list
/// @param deck     the saved deck
/// @param faction  its leader's faction, if the pool still knows the leader
/// @param opened   the deck as the builder opens it; empty when its leader can no longer lead
/// @param summary  the opened deck's counters and validation line
/// @param selected whether its list marks it selected
public record DeckRow(int index, SavedDeck deck, Optional<Faction> faction, Optional<Opened> opened,
                      Optional<DeckSummary> summary, boolean selected) {

    public DeckRow {
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(opened, "opened");
        Objects.requireNonNull(summary, "summary");
    }

    /// Whether it can be played as it opens.
    public boolean playable() {
        return summary.map(DeckSummary::legal).orElse(false);
    }
}
