package io.github.digitalsmile.gwent.profile.browse;

import io.github.digitalsmile.gwent.rules.card.CardDef;

import java.util.Objects;

/// A card of the collection browser (ADR 0078): the card and how many copies the player owns.
public record CollectionCard(CardDef card, int copies) {

    public CollectionCard {
        Objects.requireNonNull(card, "card");
        if (copies < 0) {
            throw new IllegalArgumentException(copies + " copies of card " + card.id());
        }
    }

    public boolean owned() {
        return copies > 0;
    }
}
