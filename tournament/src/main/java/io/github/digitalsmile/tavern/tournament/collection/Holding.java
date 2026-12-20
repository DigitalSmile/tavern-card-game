package io.github.digitalsmile.tavern.tournament.collection;

import java.util.Objects;

/// What one entrant holds in a Modern Run (game-flow 7.3, persistence: "every entrant's Collection, decks and
/// allowance"; ADR 0183).
///
/// @param collection the cards it owns
/// @param allowance  its Provision allowance, before the leader bonus
public record Holding(CardCollection collection, int allowance) {

    public Holding {
        Objects.requireNonNull(collection, "collection");
        if (allowance <= 0) {
            throw new IllegalArgumentException("a Provision allowance of " + allowance);
        }
    }
}
