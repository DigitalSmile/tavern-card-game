package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.Objects;

/// One line of a deck list: a card and how many copies the deck holds.
public record DeckEntry(CardDef card, int copies) {

    public DeckEntry {
        Objects.requireNonNull(card, "card");
        if (copies < 1) {
            throw new IllegalArgumentException(copies + " copies of card " + card.id());
        }
    }
}
