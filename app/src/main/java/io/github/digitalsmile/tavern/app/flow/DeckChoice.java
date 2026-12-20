package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.Objects;
import java.util.Optional;

/// A deck free play can put on either side (ADR 0078, ADR 0098).
///
/// @param name    its name
/// @param faction its leader's faction
/// @param deck    the cards
/// @param origin  where it comes from
/// @param poolId  the Predefined deck's id, for one of the pool: what a Character plays (ADR 0099)
public record DeckChoice(String name, Faction faction, Deck deck, Origin origin, Optional<String> poolId) {

    /// Where a choice comes from: names may repeat between them (a copy of a starter deck).
    public enum Origin {
        /// Game-flow's deck pool: a starter or an archetype deck (ADR 0098).
        PREDEFINED,
        FREE_PLAY,
        COLLECTION
    }

    public DeckChoice {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(poolId, "poolId");
    }

    /// A deck of the player's, from free play or their collection.
    public DeckChoice(String name, Faction faction, Deck deck, Origin origin) {
        this(name, faction, deck, origin, Optional.empty());
    }
}
