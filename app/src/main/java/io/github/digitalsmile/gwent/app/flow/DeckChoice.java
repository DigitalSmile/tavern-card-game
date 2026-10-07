package io.github.digitalsmile.gwent.app.flow;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.Objects;

/// A deck free play can put on either side (ADR 0078, ADR 0098).
///
/// @param name    its name
/// @param faction its leader's faction
/// @param deck    the cards
/// @param origin  where it comes from
public record DeckChoice(String name, Faction faction, Deck deck, Origin origin) {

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
    }
}
