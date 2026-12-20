package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

/// A deck as card ids, in deck order: the form stored in replays.
///
/// @param leaderId     card id of the leader ability
/// @param stratagemId  card id of the stratagem
/// @param cardIds      card ids of the main cards; order matters because the engine shuffles
///                     the deck with the match PRNG starting from this order
public record DeckList(int leaderId, int stratagemId, List<Integer> cardIds) {

    public DeckList {
        cardIds = List.copyOf(cardIds);
    }

    /// The ids of a deck.
    public static DeckList of(Deck deck) {
        return new DeckList(deck.leader().id(), deck.stratagem().id(),
                deck.cards().stream().map(CardDef::id).toList());
    }

    /// Resolves the ids against a catalog.
    ///
    /// @throws IllegalArgumentException if an id is unknown
    public Deck resolve(CardCatalog catalog) {
        return new Deck(catalog.require(leaderId), catalog.require(stratagemId),
                cardIds.stream().map(catalog::require).toList());
    }
}
