package io.github.digitalsmile.gwent.cards.starter;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.replay.DeckList;

import java.util.Objects;

/// One frozen starter deck: the deck a new profile of `faction` begins with (plan section 6).
///
/// @param name    English display name
/// @param faction the leader's faction
/// @param list    leader, stratagem and main cards by card id, in list order
public record StarterDeck(String name, Faction faction, DeckList list) {

    public StarterDeck {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(list, "list");
    }

    /// The deck with `catalog`'s definitions (the real pool, or the scripts' reference catalog).
    ///
    /// @throws IllegalArgumentException if the catalog lacks one of the cards
    public Deck deck(CardCatalog catalog) {
        return list.resolve(catalog);
    }
}
